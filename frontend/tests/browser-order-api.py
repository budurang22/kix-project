"""Order API UI integration contract checks using intercepted HTTP responses only."""
import json
import os
import re
from pathlib import Path
from urllib.parse import urlparse
from playwright.sync_api import sync_playwright, expect

BASE = os.environ.get("KIX_TEST_BASE_URL", "http://127.0.0.1:5186").rstrip("/")
ARTIFACTS = Path(os.environ.get("KIX_TEST_ARTIFACTS", "/private/tmp/kix-order-api-artifacts"))
ARTIFACTS.mkdir(parents=True, exist_ok=True)
ORDER = {
    "id": 72,
    "orderNumber": "ORD-20261129-992491BF",
    "productOptionId": 163,
    "productName": "Dunk Low Panda",
    "sizeMm": 270,
    "quantity": 2,
    "unitPrice": 139000,
    "totalPrice": 278000,
    "status": "ORDERED",
}
PRODUCT = {
    "id": 186,
    "brandId": 14,
    "brandName": "Nike",
    "name": "Dunk Low Panda",
    "price": 139000,
    "description": "API order fixture",
    "imageUrl": "/images/products/nike/dunk-low-panda.webp",
    "status": "ON_SALE",
    "soldOut": False,
    "options": [
        {"id": 163, "sizeMm": 270, "stock": 3},
        {"id": 164, "sizeMm": 275, "stock": 1},
    ],
}

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page(viewport={"width": 1440, "height": 950})
    requests = []
    page_errors = []
    order_posts = []

    def api(route):
        request = route.request
        parsed = urlparse(request.url)
        path = parsed.path
        requests.append((request.method, path, request.headers.get("authorization")))
        if path == "/api/auth/login":
            route.fulfill(json={"accessToken": "order-ui-token", "tokenType": "Bearer", "expiresIn": 3600})
        elif path == "/api/members/me":
            route.fulfill(json={"id": "101", "role": "USER"})
        elif path == "/api/products/186":
            route.fulfill(json=PRODUCT)
        elif path == "/api/orders" and request.method == "POST":
            order_posts.append({
                "body": request.post_data_json,
                "key": request.headers.get("idempotency-key"),
                "authorization": request.headers.get("authorization"),
            })
            if len(order_posts) == 1:
                route.fulfill(status=503, json={"title": "Service Unavailable", "status": 503, "detail": "잠시 후 같은 주문으로 재시도해 주세요.", "code": "ORDER_LOCK_TIMEOUT"})
            elif len(order_posts) == 2:
                route.fulfill(status=200, json=ORDER)
            else:
                route.fulfill(status=409, json={"title": "Conflict", "status": 409, "detail": "선택한 사이즈의 재고가 부족합니다.", "code": "OUT_OF_STOCK"})
        elif path == "/api/orders" and request.method == "GET":
            route.fulfill(json={"content": [ORDER], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1})
        elif path == "/api/orders/72":
            route.fulfill(json=ORDER)
        else:
            route.fulfill(status=404, json={"title": "Not Found", "status": 404, "detail": "테스트 응답이 준비되지 않았습니다."})

    page.route(BASE + "/api/**", api)
    page.on("pageerror", lambda error: page_errors.append(str(error)))

    def navigate_spa(path):
        page.evaluate(
            '(path) => { history.pushState({}, "", path); dispatchEvent(new PopStateEvent("popstate")); }',
            path,
        )

    page.goto(BASE + "/login", wait_until="networkidle")
    page.get_by_label("이메일", exact=True).fill("order-ui@example.com")
    page.get_by_label("비밀번호", exact=True).fill("fixture-password")
    page.get_by_role("button", name="로그인", exact=True).click()
    expect(page).to_have_url(re.compile(r"/my$"))

    navigate_spa("/products/186")
    page.get_by_role("button", name="270 3개 남음", exact=True).click()
    page.get_by_role("button", name="수량 늘리기").click()
    page.get_by_role("button", name="주문 확인", exact=True).click()
    expect(page.get_by_role("heading", name="주문 확인")).to_be_visible()
    expect(page.get_by_text("주문 생성 시 재고가 차감되고 실제 결제는 진행되지 않음을 확인했습니다.")).to_be_visible()
    page.get_by_role("checkbox").check()
    page.get_by_role("button", name="주문 확정", exact=True).click()
    expect(page.get_by_role("alert")).to_contain_text("같은 주문으로 재시도해 주세요.")
    page.get_by_role("button", name="같은 주문으로 재시도", exact=True).click()
    expect(page).to_have_url(re.compile(r"/orders/72$"))
    expect(page.get_by_role("heading", name="주문 상세")).to_be_visible()
    expect(page.get_by_text("278,000원", exact=True)).to_be_visible()
    expect(page.get_by_text("주문 번호: " + ORDER["orderNumber"], exact=True)).to_be_visible()
    assert len(order_posts) == 2, order_posts
    assert order_posts[0]["key"] == order_posts[1]["key"], order_posts
    assert re.fullmatch(r"[A-Za-z0-9_-]{16,64}", order_posts[0]["key"])
    assert order_posts[0]["body"] == {"productOptionId": 163, "quantity": 2}, order_posts
    assert "price" not in order_posts[0]["body"]
    assert order_posts[0]["authorization"] == "Bearer order-ui-token"

    navigate_spa("/my")
    expect(page.get_by_role("heading", name="주문 내역")).to_be_visible()
    expect(page.get_by_text(ORDER["orderNumber"], exact=True)).to_be_visible()
    assert any(method == "GET" and path == "/api/orders" and auth == "Bearer order-ui-token" for method, path, auth in requests)

    navigate_spa("/products/186")
    page.get_by_role("button", name="275 1개 남음", exact=True).click()
    page.get_by_role("button", name="주문 확인", exact=True).click()
    page.get_by_role("checkbox").check()
    page.get_by_role("button", name="주문 확정", exact=True).click()
    expect(page.get_by_role("alert")).to_contain_text("재고가 부족합니다.")
    expect(page.get_by_role("link", name="최신 사이즈·재고 다시 선택")).to_be_visible()
    assert len(order_posts) == 3
    assert order_posts[2]["key"] != order_posts[1]["key"]

    assert not page_errors, page_errors
    page.screenshot(path=str(ARTIFACTS / "order-conflict-1440.png"), full_page=True)
    assert all(auth == "Bearer order-ui-token" for method, path, auth in requests if path.startswith("/api/orders"))
    print(json.dumps({"pass": True, "posts": len(order_posts), "stable_retry_key": order_posts[0]["key"] == order_posts[1]["key"], "new_intent_key": order_posts[2]["key"] != order_posts[1]["key"], "requests": len(requests), "page_errors": len(page_errors)}, ensure_ascii=False))
    browser.close()
