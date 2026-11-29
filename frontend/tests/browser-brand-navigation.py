"""Brand discovery and header hash navigation with paginated API fixtures."""
import os
import re
from urllib.parse import parse_qs, urlparse
from playwright.sync_api import sync_playwright, expect

base = os.environ.get('KIX_TEST_BASE_URL', 'http://127.0.0.1:5186')
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page(viewport={'width': 1280, 'height': 900})
    requests = []
    errors = []
    records = [
        {
            'id': index,
            'brandId': 4 if index == 21 else 3,
            'brandName': 'adidas' if index == 21 else 'Nike',
            'name': f'Runner {index}',
            'price': 100000 + index,
            'imageUrl': None,
            'status': 'ON_SALE',
            'soldOut': False,
        }
        for index in range(1, 22)
    ]
    page.on('pageerror', lambda error: errors.append(str(error)))

    def products(route):
        parsed = urlparse(route.request.url)
        query = parse_qs(parsed.query)
        requests.append((parsed.path, query))
        brand_id = query.get('brandId', [''])[0]
        keyword = query.get('keyword', [''])[0]
        filtered = [
            item for item in records
            if (not brand_id or str(item['brandId']) == brand_id)
            and keyword.casefold() in item['name'].casefold()
        ]
        page_number = int(query.get('page', ['0'])[0])
        size = int(query.get('size', ['20'])[0])
        route.fulfill(json={
            'content': filtered[page_number * size:(page_number + 1) * size],
            'page': page_number,
            'size': size,
            'totalElements': len(filtered),
            'totalPages': (len(filtered) + size - 1) // size,
        })

    page.route(base + '/api/products**', products)
    page.goto(base + '/')
    expect(page.get_by_role('link', name='adidas', exact=True)).to_be_visible()
    expect(page.get_by_role('link', name='Nike', exact=True)).to_be_visible()
    assert any(query.get('page') == ['1'] for path, query in requests if path == '/api/products')

    page.get_by_role('link', name='브랜드', exact=True).click()
    expect(page).to_have_url(re.compile(r'/#brands$'))
    page.wait_for_function("document.getElementById('brands')?.getBoundingClientRect().top <= 1")

    page.get_by_role('link', name='상품', exact=True).click()
    expect(page.locator('article')).to_have_count(20)
    expect(page.get_by_role('button', name='adidas', exact=True)).to_be_visible()
    page.get_by_role('button', name='다음', exact=True).click()
    expect(page.locator('article')).to_have_count(1)
    expect(page.locator('article')).to_contain_text('Runner 21')
    expect(page.get_by_role('button', name='adidas', exact=True)).to_be_visible()
    page.get_by_role('button', name='adidas', exact=True).click()
    expect(page).to_have_url(re.compile(r'brandId=4'))
    page.wait_for_load_state('networkidle')
    expect(page.locator('article')).to_have_count(1)
    expect(page.locator('article')).to_contain_text('Runner 21')
    assert any(query.get('brandId') == ['4'] for path, query in requests if path == '/api/products'), requests

    page.get_by_role('link', name='브랜드', exact=True).click()
    expect(page).to_have_url(re.compile(r'/#brands$'))
    page.wait_for_function("document.getElementById('brands')?.getBoundingClientRect().top <= 1")
    assert not errors, errors
    print('PASS: home brand catalog collects all API pages; page-two-only brand is available and filters correctly; header hash scroll works from home and products')
    browser.close()
