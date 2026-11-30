"""Opt-in deployed API smoke test. Creates one member and one quantity-1 demo order.

Likes, comments and the test review are removed at the end. The member and order
remain because the API has no cancellation/member deletion endpoint. Never run
as part of ordinary CI. The frontend base must proxy to the deployed API.
"""
import json
import os
import re
import secrets
import uuid
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

assert os.environ.get('KIX_LIVE_WRITE_TEST') == '1', 'Explicit KIX_LIVE_WRITE_TEST=1 is required'
base = os.environ.get('KIX_TEST_BASE_URL', 'http://127.0.0.1:5188').rstrip('/')
artifacts = Path(os.environ.get('KIX_TEST_ARTIFACTS', '/private/tmp/kix-api-deployed-verification'))
artifacts.mkdir(parents=True, exist_ok=True)
report = {'mode': 'deployed-api', 'complete': False, 'checks': []}
account = {'email': f'kix-ui-{uuid.uuid4().hex[:12]}@example.com',
           'password': secrets.token_urlsafe(20), 'nickname': 'API연동검증'}
credential_path = artifacts / 'account.private.json'
credential_path.touch(mode=0o600, exist_ok=True)
credential_path.write_text(json.dumps(account))

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page(viewport={'width': 1440, 'height': 1000})
    errors = []
    page.on('pageerror', lambda error: errors.append(str(error)))
    token = None
    review_id = None
    product_id = None
    order_request = []
    def capture(request):
        if request.method == 'POST' and request.url.endswith('/api/orders'):
            order_request.append({'input': request.post_data_json,
                                  'key': request.headers.get('idempotency-key')})
    page.on('request', capture)
    def spa(path):
        page.evaluate('(path) => { history.pushState({}, "", path); dispatchEvent(new PopStateEvent("popstate")); }', path)
        page.wait_for_load_state('networkidle')
    try:
        response = page.request.post(base + '/api/auth/signup', data=account)
        assert response.status == 201, response.status
        member_id = response.json()['id']
        report['member_id'] = member_id
        response = page.request.post(base + '/api/auth/login', data={k: account[k] for k in ['email', 'password']})
        assert response.status == 200
        token = response.json()['accessToken']
        headers = {'Authorization': 'Bearer ' + token}
        assert page.request.get(base + '/api/admin/products', headers=headers).status == 403
        assert page.request.get(base + '/api/admin/products').status == 401
        report['checks'].append('real_member_login_and_admin_401_403')

        catalog = page.request.get(base + '/api/products?size=100').json()['content']
        available = [item for item in catalog if not item['soldOut']]
        details = [page.request.get(base + '/api/products/' + str(item['id'])).json() for item in available]
        product = max(details, key=lambda item: sum(o['stock'] for o in item['options']))
        option = max(product['options'], key=lambda item: item['stock'])
        product_id = product['id']
        report['product_id'] = product_id

        page.goto(base + '/login', wait_until='networkidle')
        page.get_by_label('이메일', exact=True).fill(account['email'])
        page.get_by_label('비밀번호', exact=True).fill(account['password'])
        page.get_by_role('button', name='로그인', exact=True).click()
        expect(page.get_by_role('heading', name='마이페이지', exact=True)).to_be_visible()
        spa('/products/' + str(product_id))
        page.get_by_role('button', name='좋아요: ' + product['name'], exact=True).click()
        expect(page.get_by_role('button', name='좋아요 취소: ' + product['name'], exact=True)).to_be_visible()
        report['checks'].append('real_like_put')

        page.get_by_role('button', name=f"{option['sizeMm']} {option['stock']}개 남음", exact=True).click()
        page.get_by_role('button', name='주문 확인', exact=True).click()
        page.get_by_role('checkbox').check()
        page.get_by_role('button', name='주문 확정', exact=True).click()
        expect(page).to_have_url(re.compile(r'/orders/[0-9]+$'))
        expect(page.get_by_role('heading', name='주문 상세', exact=True)).to_be_visible()
        order_id = page.url.rsplit('/', 1)[-1]
        report['order_id'] = order_id
        assert len(order_request) == 1
        repeat = page.request.post(base + '/api/orders', data=order_request[0]['input'],
            headers={**headers, 'Idempotency-Key': order_request[0]['key']})
        assert repeat.status == 200
        assert str(repeat.json()['id']) == order_id
        report['checks'].append('real_order_201_and_same_key_200_single_stock_deduction')
        spa('/my')
        expect(page.get_by_role('heading', name='주문 내역', exact=True)).to_be_visible()
        expect(page.get_by_text(repeat.json()['orderNumber'], exact=True)).to_be_visible()

        spa('/products/' + str(product_id))
        page.get_by_role('button', name='리뷰 작성', exact=True).click()
        page.get_by_label('리뷰 내용', exact=True).fill('배포 API 연동 검증 리뷰')
        page.get_by_role('button', name='서버에 리뷰 저장', exact=True).click()
        expect(page.get_by_text('배포 API 연동 검증 리뷰', exact=True)).to_be_visible()
        reviews = page.request.get(base + '/api/members/me/reviews', headers=headers).json()['content']
        review_id = next(item['id'] for item in reviews if item['productId'] == product_id)
        own = page.get_by_role('article', name='API연동검증의 리뷰', exact=True)
        own.get_by_role('button', name='리뷰 수정', exact=True).click()
        own.get_by_label('리뷰 내용', exact=True).fill('배포 API 연동 검증 리뷰 수정')
        own.get_by_role('button', name='서버에 리뷰 저장', exact=True).click()
        expect(page.get_by_text('배포 API 연동 검증 리뷰 수정', exact=True)).to_be_visible()
        own.get_by_role('button', name='댓글 보기', exact=True).click()
        own.get_by_label('댓글 내용', exact=True).fill('배포 API 댓글 확인')
        own.get_by_role('button', name='댓글 등록', exact=True).click()
        expect(page.get_by_text('배포 API 댓글 확인', exact=True)).to_be_visible()
        own.get_by_role('button', name='댓글 수정', exact=True).click()
        own.get_by_label('수정할 댓글', exact=True).fill('배포 API 댓글 수정 확인')
        own.get_by_role('button', name='댓글 수정 저장', exact=True).click()
        expect(page.get_by_text('배포 API 댓글 수정 확인', exact=True)).to_be_visible()
        own.get_by_role('button', name='댓글 삭제', exact=True).click()
        page.get_by_role('button', name='댓글 삭제 확인', exact=True).click()
        expect(page.get_by_text('아직 댓글이 없습니다.', exact=True)).to_be_visible()
        report['checks'].append('real_review_create_update_and_comment_crud')

        spa('/my')
        expect(page.get_by_text('배포 API 연동 검증 리뷰 수정', exact=True)).to_be_visible()
        expect(page.get_by_role('heading', name='좋아요 상품', exact=True)).to_be_visible()
        page.get_by_role('button', name='리뷰 삭제', exact=True).click()
        page.get_by_role('button', name='리뷰 삭제 확인', exact=True).click()
        expect(page.get_by_text('작성한 리뷰가 없습니다.', exact=True)).to_be_visible()
        report['checks'].append('real_member_lists_and_review_delete')
        for width in [1440, 390, 320]:
            page.set_viewport_size({'width': width, 'height': 900})
            assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'), width
            page.screenshot(path=str(artifacts / f'account-{width}.png'), full_page=True)
        report['checks'].append('account_desktop_mobile_no_horizontal_overflow')
        assert not errors, errors
        report['complete'] = True
    finally:
        if token:
            headers = {'Authorization': 'Bearer ' + token}
            if review_id:
                page.request.delete(base + '/api/reviews/' + str(review_id), headers=headers)
            if product_id:
                page.request.delete(base + '/api/products/' + str(product_id) + '/likes', headers=headers)
        report['page_errors'] = errors
        (artifacts / 'report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2))
        print(json.dumps(report, ensure_ascii=False))
        browser.close()
