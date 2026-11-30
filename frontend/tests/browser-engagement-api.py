"""API fixture browser flow; every write request is intercepted locally."""
import os
from urllib.parse import urlparse
from playwright.sync_api import sync_playwright, expect

base = os.environ.get('KIX_TEST_BASE_URL', 'http://127.0.0.1:5186')
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page(viewport={'width': 1280, 'height': 900})
    errors = []
    calls = []
    state = {'liked': True, 'review': None, 'purchaseRequired': True, 'comments': []}
    page.on('pageerror', lambda error: errors.append(str(error)))

    product = {
        'id': 107, 'brandId': 3, 'brandName': 'Nike', 'name': 'KIX Runner',
        'price': 139000, 'imageUrl': '/images/products/nike/runner.webp',
        'status': 'ON_SALE', 'soldOut': False, 'description': '데모 상품',
        'likeCount': 2, 'liked': state['liked'],
        'options': [{'id': 163, 'sizeMm': 270, 'stock': 4}],
    }

    def make_review():
        return {
            'id': 22, 'productId': 107, 'productName': 'KIX Runner',
            'nickname': '테스트 회원', 'rating': 5, 'content': '편하고 좋아요.',
            'createdAt': '2026-11-29T13:47:25.287223',
            'updatedAt': '2026-11-29T13:47:25.287223', 'mine': True,
        }

    def page_result(content):
        return {'content': content, 'page': 0, 'size': 20,
                'totalElements': len(content), 'totalPages': 1}

    def api(route):
        request = route.request
        parsed = urlparse(request.url)
        method = request.method
        calls.append((method, parsed.path, request.headers.get('authorization')))
        if parsed.path.endswith('/auth/login'):
            route.fulfill(json={'accessToken': 'engagement-ui-token', 'tokenType': 'Bearer', 'expiresIn': 3600})
        elif parsed.path.endswith('/members/me'):
            route.fulfill(json={'id': 101, 'role': 'USER'})
        elif parsed.path == '/api/products/107' and method == 'GET':
            route.fulfill(json={**product, 'liked': state['liked'] if request.headers.get('authorization') else False})
        elif parsed.path == '/api/products/107/likes' and method in ('PUT', 'DELETE'):
            state['liked'] = method == 'PUT'
            route.fulfill(status=204, body='')
        elif parsed.path == '/api/products/107/reviews' and method == 'GET':
            route.fulfill(json=page_result(([state['review']] if state['review'] else []) + [{**make_review(), 'id': 23, 'nickname': '다른 회원', 'mine': False, 'content': '다른 회원의 리뷰'}]))
        elif parsed.path == '/api/products/107/reviews' and method == 'POST':
            if state['purchaseRequired']:
                route.fulfill(status=403, json={'detail': '구매 이력이 필요합니다.', 'code': 'PURCHASE_REQUIRED'})
            else:
                state['review'] = make_review()
                route.fulfill(status=201, json=state['review'])
        elif parsed.path == '/api/reviews/22' and method == 'PATCH':
            state['review'] = {**state['review'], **request.post_data_json, 'updatedAt': '2026-11-29T13:50:00', 'mine': True}
            route.fulfill(json=state['review'])
        elif parsed.path == '/api/reviews/22' and method == 'DELETE':
            state['review'] = None
            state['comments'] = []
            route.fulfill(status=204, body='')
        elif parsed.path == '/api/reviews/22/comments' and method == 'GET':
            route.fulfill(json=page_result(state['comments']))
        elif parsed.path == '/api/reviews/22/comments' and method == 'POST':
            comment = {'id': 51, 'reviewId': 22, 'nickname': '댓글 회원',
                       'content': request.post_data_json['content'], 'mine': True,
                       'createdAt': '2026-11-30T10:00:00', 'updatedAt': '2026-11-30T10:00:00'}
            state['comments'] = [comment]
            route.fulfill(status=201, json=comment)
        elif parsed.path == '/api/comments/51' and method == 'PATCH':
            state['comments'][0]['content'] = request.post_data_json['content']
            route.fulfill(json=state['comments'][0])
        elif parsed.path == '/api/comments/51' and method == 'DELETE':
            state['comments'] = []
            route.fulfill(status=204, body='')
        elif parsed.path == '/api/members/me/likes':
            route.fulfill(json=page_result([{**product, 'liked': True}]))
        elif parsed.path == '/api/members/me/reviews':
            route.fulfill(json=page_result([state['review']] if state['review'] else []))
        elif parsed.path == '/api/orders':
            route.fulfill(json=page_result([]))
        else:
            route.fulfill(status=404, json={'detail': f'fixture path missing: {method} {parsed.path}'})

    page.route(base + '/api/**', api)
    page.goto(base + '/products/107')
    expect(page.get_by_role('button', name='좋아요: KIX Runner')).to_be_visible()
    page.get_by_role('button', name='좋아요: KIX Runner').click()
    expect(page.get_by_role('heading', name='로그인')).to_be_visible()
    page.get_by_label('이메일', exact=True).fill('engagement@example.com')
    page.get_by_label('비밀번호', exact=True).fill('ui-test-password')
    page.get_by_role('button', name='로그인', exact=True).click()
    expect(page.get_by_role('link', name='마이페이지')).to_be_visible()
    expect(page.get_by_role('button', name='좋아요 취소: KIX Runner')).to_be_visible()
    expect(page.get_by_role('button', name='좋아요 취소: KIX Runner')).to_be_visible()
    page.get_by_role('button', name='좋아요 취소: KIX Runner').click()
    expect(page.get_by_role('button', name='좋아요: KIX Runner')).to_be_visible()
    page.get_by_role('button', name='좋아요: KIX Runner').click()
    expect(page.get_by_role('button', name='좋아요 취소: KIX Runner')).to_be_visible()
    assert ('PUT', '/api/products/107/likes', 'Bearer engagement-ui-token') in calls
    assert ('DELETE', '/api/products/107/likes', 'Bearer engagement-ui-token') in calls

    page.get_by_role('button', name='리뷰 작성', exact=True).click()
    page.get_by_label('리뷰 내용').fill('편하고 좋아요.')
    page.get_by_role('button', name='서버에 리뷰 저장').click()
    expect(page.get_by_role('alert')).to_contain_text('구매 이력이 필요합니다.')
    state['purchaseRequired'] = False
    page.get_by_role('button', name='서버에 리뷰 저장').click()
    expect(page.get_by_text('테스트 회원', exact=True)).to_be_visible()
    page.get_by_role('button', name='내 리뷰 수정', exact=True).click()
    page.get_by_label('리뷰 내용').fill('더 편하고 좋아요.')
    page.get_by_role('button', name='서버에 리뷰 저장').click()
    expect(page.get_by_text('더 편하고 좋아요.', exact=True)).to_be_visible()
    assert ('POST', '/api/products/107/reviews', 'Bearer engagement-ui-token') in calls
    assert ('PATCH', '/api/reviews/22', 'Bearer engagement-ui-token') in calls

    foreign = page.get_by_role('article', name='다른 회원의 리뷰', exact=True)
    expect(foreign.get_by_role('button', name='리뷰 수정', exact=True)).to_have_count(0)
    expect(foreign.get_by_role('button', name='리뷰 삭제', exact=True)).to_have_count(0)
    page.get_by_role('article', name='테스트 회원의 리뷰', exact=True).get_by_role('button', name='댓글 보기', exact=True).click()
    expect(page.get_by_text('아직 댓글이 없습니다.', exact=True)).to_be_visible()
    page.get_by_label('댓글 내용', exact=True).fill('댓글 API 확인')
    page.get_by_role('button', name='댓글 등록', exact=True).click()
    expect(page.get_by_text('댓글 API 확인', exact=True)).to_be_visible()
    page.get_by_role('button', name='댓글 수정', exact=True).click()
    page.get_by_label('수정할 댓글', exact=True).fill('수정한 댓글')
    page.get_by_role('button', name='댓글 수정 저장', exact=True).click()
    expect(page.get_by_text('수정한 댓글', exact=True)).to_be_visible()
    page.set_viewport_size({'width': 390, 'height': 900})
    assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
    page.set_viewport_size({'width': 1280, 'height': 900})
    page.get_by_role('button', name='댓글 삭제', exact=True).click()
    page.get_by_role('button', name='댓글 삭제 확인', exact=True).click()
    expect(page.get_by_text('아직 댓글이 없습니다.', exact=True)).to_be_visible()
    assert ('POST', '/api/reviews/22/comments', 'Bearer engagement-ui-token') in calls
    assert ('PATCH', '/api/comments/51', 'Bearer engagement-ui-token') in calls
    assert ('DELETE', '/api/comments/51', 'Bearer engagement-ui-token') in calls

    page.get_by_role('link', name='마이페이지').click()
    expect(page.get_by_role('heading', name='좋아요 상품')).to_be_visible()
    expect(page.get_by_role('link', name='KIX Runner').first).to_be_visible()
    expect(page.get_by_role('heading', name='내 리뷰')).to_be_visible()
    expect(page.get_by_text('더 편하고 좋아요.', exact=True)).to_be_visible()
    assert ('GET', '/api/members/me/likes', 'Bearer engagement-ui-token') in calls
    assert ('GET', '/api/members/me/reviews', 'Bearer engagement-ui-token') in calls
    page.get_by_role('button', name='리뷰 수정', exact=True).click()
    page.get_by_label('리뷰 내용').fill('마이페이지에서 수정')
    page.get_by_role('button', name='서버에 리뷰 저장').click()
    expect(page.get_by_text('마이페이지에서 수정', exact=True)).to_be_visible()
    page.get_by_role('button', name='리뷰 삭제', exact=True).click()
    page.get_by_role('button', name='리뷰 삭제 확인', exact=True).click()
    expect(page.get_by_text('작성한 리뷰가 없습니다.', exact=True)).to_be_visible()
    assert ('DELETE', '/api/reviews/22', 'Bearer engagement-ui-token') in calls
    assert not errors, errors
    print('PASS: Bearer, like PUT/DELETE, review list/create PURCHASE_REQUIRED/update, member likes/reviews; writes intercepted, no backend data changed')
    browser.close()
