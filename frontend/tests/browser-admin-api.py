"""Admin API fixture CRUD flow; no real catalog or inventory mutation."""
import os
from urllib.parse import urlparse
from playwright.sync_api import sync_playwright, expect

base = os.environ.get('KIX_TEST_BASE_URL', 'http://127.0.0.1:5186')
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page(viewport={'width': 1280, 'height': 900})
    calls = []
    errors = []
    state = {'product': None, 'nextOptionId': 803}
    page.on('pageerror', lambda error: errors.append(str(error)))

    def list_item(product):
        return {key: product[key] for key in ('id', 'brandId', 'brandName', 'name', 'price', 'imageUrl', 'status', 'soldOut', 'totalStock')} | {'optionCount': len(product['options'])}

    def page_data(items):
        return {'content': items, 'page': 0, 'size': 20, 'totalElements': len(items), 'totalPages': 1 if items else 0}

    def api(route):
        request = route.request
        parsed = urlparse(request.url)
        body = request.post_data_json if request.post_data else None
        calls.append((request.method, parsed.path, body, request.headers.get('authorization')))
        if parsed.path.endswith('/auth/login'):
            route.fulfill(json={'accessToken': 'admin-ui-token', 'tokenType': 'Bearer', 'expiresIn': 3600})
        elif parsed.path.endswith('/members/me'):
            route.fulfill(json={'id': 77, 'role': 'ADMIN'})
        elif parsed.path == '/api/brands':
            route.fulfill(json=[{'id': 1, 'name': 'Nike'}, {'id': 2, 'name': 'adidas'}])
        elif parsed.path == '/api/admin/products' and request.method == 'GET':
            records = [list_item(state['product'])] if state['product'] else []
            route.fulfill(json=page_data(records))
        elif parsed.path == '/api/admin/products/301' and request.method == 'GET':
            route.fulfill(status=404, json={'detail': '상품이 없습니다.'}) if not state['product'] else route.fulfill(json=state['product'])
        elif parsed.path == '/api/products' and request.method == 'POST':
            state['product'] = {
                'id': 301, **body, 'brandName': 'Nike' if body['brandId'] == 1 else 'adidas', 'soldOut': False,
                'totalStock': sum(option['stock'] for option in body['options']),
                'options': [{'id': 802 + index, **option} for index, option in enumerate(body['options'])],
            }
            route.fulfill(status=201, json=state['product'])
        elif parsed.path == '/api/products/301' and request.method == 'PATCH':
            state['product'].update(body)
            route.fulfill(json=state['product'])
        elif parsed.path == '/api/products/301/options' and request.method == 'POST':
            state['product']['options'].append({'id': state['nextOptionId'], **body})
            state['nextOptionId'] += 1
            state['product']['totalStock'] = sum(option['stock'] for option in state['product']['options'])
            route.fulfill(status=201, json=state['product']['options'][-1])
        elif parsed.path.startswith('/api/products/301/options/') and request.method == 'PATCH':
            option_id = int(parsed.path.rsplit('/', 1)[-1])
            option = next(item for item in state['product']['options'] if item['id'] == option_id)
            option.update({key: value for key, value in body.items() if key != 'stockDelta'})
            if 'stockDelta' in body:
                option['stock'] += body['stockDelta']
            state['product']['totalStock'] = sum(item['stock'] for item in state['product']['options'])
            route.fulfill(json=option)
        elif parsed.path == '/api/products/301' and request.method == 'DELETE':
            state['product'] = None
            route.fulfill(status=204, body='')
        else:
            route.fulfill(status=404, json={'detail': f'fixture path missing: {request.method} {parsed.path}'})

    page.route(base + '/api/**', api)
    page.goto(base + '/admin')
    expect(page.get_by_role('heading', name='로그인')).to_be_visible()
    page.get_by_label('이메일', exact=True).fill('admin@example.com')
    page.get_by_label('비밀번호', exact=True).fill('ui-test-password')
    page.get_by_role('button', name='로그인', exact=True).click()
    expect(page.get_by_role('heading', name='관리자 상품')).to_be_visible()
    expect(page.get_by_text('ADMIN PRODUCT MANAGEMENT · API')).to_be_visible()

    page.get_by_role('navigation', name='관리자 메뉴').get_by_role('link', name='상품 등록').click()
    page.get_by_label('상품명', exact=True).fill('KIX Runner')
    page.get_by_label('상품 브랜드', exact=True).select_option('2')
    page.get_by_label('가격 (원)', exact=True).fill('139000')
    page.get_by_label('사이즈 (mm) 옵션 1', exact=True).fill('270')
    page.get_by_label('재고 옵션 1', exact=True).fill('4')
    page.get_by_role('button', name='상품 등록 저장', exact=True).click()
    expect(page.get_by_role('heading', name='상품 수정')).to_be_visible()
    expect(page.get_by_text('상품을 등록했습니다.')).to_be_visible()

    expect(page.get_by_label('상품 브랜드', exact=True)).to_have_value('2')
    page.get_by_label('상품명', exact=True).fill('KIX Runner v2')
    page.get_by_label('재고 옵션 1', exact=True).fill('6')
    page.get_by_role('button', name='사이즈 옵션 추가', exact=True).click()
    page.get_by_label('사이즈 (mm) 옵션 2', exact=True).fill('280')
    page.get_by_label('재고 옵션 2', exact=True).fill('1')
    page.get_by_role('button', name='상품 수정 저장', exact=True).click()
    expect(page.get_by_role('heading', name='관리자 상품')).to_be_visible()
    expect(page.get_by_text('KIX Runner v2')).to_be_visible()
    assert ('PATCH', '/api/products/301/options/802', {'stockDelta': 2}, 'Bearer admin-ui-token') in calls
    assert ('POST', '/api/products/301/options', {'sizeMm': 280, 'stock': 1}, 'Bearer admin-ui-token') in calls

    page.get_by_role('button', name='KIX Runner v2 삭제').click()
    page.get_by_role('button', name='상품 삭제 확인', exact=True).click()
    expect(page.get_by_text('조건에 맞는 상품이 없습니다.')).to_be_visible()
    assert ('DELETE', '/api/products/301', None, 'Bearer admin-ui-token') in calls
    assert not errors, errors
    print('PASS: ADMIN role UI, server list/brands/create/edit/options via stockDelta/logical delete; intercepted fixtures only')
    browser.close()
