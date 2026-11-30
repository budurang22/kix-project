"""Read-only live design integration checks for the seeded catalog.

Set KIX_STOPPED_PRODUCT_ID to the seeded STOPPED product's database ID. The
public API intentionally hides that product, so the test cannot discover it
from the catalog response.
"""
import json
import os
from pathlib import Path
from urllib.parse import parse_qs, urlparse
from playwright.sync_api import sync_playwright, expect

BASE = os.environ.get("KIX_TEST_BASE_URL", "http://127.0.0.1:5184").rstrip("/")
ARTIFACTS = Path(os.environ.get("KIX_TEST_ARTIFACTS", "/private/tmp/kix-design-v1-artifacts"))
STOPPED_PRODUCT_ID = os.environ.get("KIX_STOPPED_PRODUCT_ID")
ARTIFACTS.mkdir(parents=True, exist_ok=True)
REPORT = {"mode": "live-read", "checks": [], "screenshots": [], "image_urls": []}

def record(name):
    REPORT["checks"].append(name)

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page(viewport={"width": 1440, "height": 1000}, device_scale_factor=1)
    page_errors = []
    image_failures = []
    expected_image_404s = set()
    api_responses = []
    page.on("pageerror", lambda error: page_errors.append(str(error)))
    page.on(
        "response",
        lambda response: api_responses.append(
            {"url": response.url, "status": response.status}
        ) if "/api/products" in response.url else None,
    )
    page.on(
        "response",
        lambda response: image_failures.append(
            {"url": response.url, "status": response.status}
        ) if "/images/" in response.url and response.status >= 400 and response.url not in expected_image_404s else None,
    )

    catalog_response = page.request.get(BASE + "/api/products?page=0&size=20")
    assert catalog_response.status == 200
    catalog = catalog_response.json()
    products = catalog["content"]
    assert catalog["totalElements"] == len(products), catalog
    assert all(item["status"] != "STOPPED" for item in products), products
    assert len(products) > 0, "The live public catalog is empty; seed the development products first."
    assert all(item["imageUrl"] for item in products)
    for product in products:
        asset = page.request.get(BASE + product["imageUrl"])
        assert asset.status == 200, (product["imageUrl"], asset.status)
        assert asset.headers.get("content-type", "").startswith("image/")
        REPORT["image_urls"].append(product["imageUrl"])
    record("public_products_exclude_stopped_items_and_images_match_local_assets")

    for path in [
        "/favicon.svg",
        "/favicon.png",
        "/images/brand/logo-white.svg",
        "/images/brand/logo-black.svg",
        "/images/banners/hero-desktop.webp",
        "/images/banners/hero-mobile.webp",
    ]:
        response = page.request.get(BASE + path)
        assert response.status == 200, (path, response.status)
    record("logos_favicons_and_desktop_mobile_banners_load")

    page.goto(BASE + "/", wait_until="networkidle")
    expect(page.get_by_role("heading", name="GET YOUR NEXT KICKS.")).to_be_visible()
    expect(page.get_by_role("img", name="KIX.").first).to_be_visible()
    expect(page.get_by_role("heading", name="브랜드 탐색")).to_be_visible()
    expect(page.get_by_role("link", name="Nike", exact=True).first).to_be_visible()
    expect(page.get_by_role("link", name="New Balance", exact=True).first).to_be_visible()
    expect(page.get_by_role("link", name="adidas", exact=True).first).to_be_visible()
    expect(page.get_by_text("상품 이미지는 AI 생성 데모 이미지이며 공식 제품 사진이 아닙니다.")).to_be_visible()
    hero = page.locator(".hero-banner__image")
    assert hero.evaluate("(img) => img.complete && img.naturalWidth > 0")
    page.locator("#main").evaluate("(element) => element.blur()")
    page.screenshot(path=str(ARTIFACTS / "home-1440.png"), full_page=True)
    REPORT["screenshots"].append(str(ARTIFACTS / "home-1440.png"))
    record("home_real_api_brands_hero_and_demo_notice")

    page.goto(BASE + "/products", wait_until="networkidle")
    expect(page.locator("article")).to_have_count(len(products))
    expect(page.get_by_text(f"총 {len(products)}개", exact=True)).to_be_visible()
    expect(page.locator("article img")).to_have_count(len(products))
    for image in page.locator("article img").all():
        assert image.evaluate("(img) => img.complete && img.naturalWidth > 0")
    page.screenshot(path=str(ARTIFACTS / "products-1440.png"), full_page=True)
    REPORT["screenshots"].append(str(ARTIFACTS / "products-1440.png"))
    record("product_list_uses_api_names_prices_and_images")

    nike_products = [item for item in products if item["brandName"] == "Nike"]
    nike_brand_ids = {item["brandId"] for item in nike_products}
    assert nike_products and len(nike_brand_ids) == 1, nike_products
    nike_brand_id = nike_brand_ids.pop()

    filters = page.get_by_role("region", name="브랜드 필터")
    expect(filters.get_by_role("button", name="Nike", exact=True)).to_be_visible()
    filters.get_by_role("button", name="Nike", exact=True).click()
    expect(page.locator("article")).to_have_count(len(nike_products))
    assert parse_qs(urlparse(page.url).query).get("brandId") == [str(nike_brand_id)], page.url
    page.get_by_role("link", name="초기화", exact=True).click()
    expect(page.locator("article")).to_have_count(len(products))
    page.locator("#product-search").fill("Dunk Low Panda")
    page.get_by_role("button", name="검색 적용").click()
    expect(page.locator("article")).to_have_count(1)
    expect(page.get_by_role("heading", name="Dunk Low Panda")).to_be_visible()
    record("server_keyword_brand_filter_and_reset")

    available = next(item for item in products if item["status"] == "ON_SALE" and not item["soldOut"])
    sold_out = next(item for item in products if item["status"] == "ON_SALE" and item["soldOut"])
    page.goto(BASE + "/products/" + str(available["id"]), wait_until="networkidle")
    expect(page.get_by_role("heading", name=available["name"], exact=True)).to_be_visible()
    expect(page.get_by_text(available["price"].__format__(",") + "원", exact=True)).to_be_visible()
    expect(page.get_by_role("button", name="주문 확인", exact=True)).to_be_disabled()
    expect(page.get_by_text("AI 생성 데모 이미지").first).to_be_visible()
    enabled_sizes = page.locator("fieldset button:enabled")
    assert enabled_sizes.count() > 0
    assert enabled_sizes.count() < len(page.locator("fieldset button").all())
    page.screenshot(path=str(ARTIFACTS / "detail-1440.png"), full_page=True)
    REPORT["screenshots"].append(str(ARTIFACTS / "detail-1440.png"))
    record("detail_live_price_size_stock_and_order_waits_for_selection")

    page.goto(BASE + "/products/" + str(sold_out["id"]), wait_until="networkidle")
    expect(page.locator("fieldset button:enabled")).to_have_count(0)
    expect(page.get_by_text("모든 사이즈가 품절되었습니다.", exact=True)).to_be_visible()
    record("sold_out_product_state_follows_api_contract")

    assert STOPPED_PRODUCT_ID, (
        "Set KIX_STOPPED_PRODUCT_ID to the database ID of the seeded STOPPED product; "
        "the public catalog intentionally no longer exposes that ID."
    )
    assert STOPPED_PRODUCT_ID.isdecimal(), STOPPED_PRODUCT_ID
    stopped_response = page.request.get(BASE + "/api/products/" + STOPPED_PRODUCT_ID)
    assert stopped_response.status == 404, (STOPPED_PRODUCT_ID, stopped_response.status)
    page.goto(BASE + "/products/" + STOPPED_PRODUCT_ID, wait_until="networkidle")
    expect(page.get_by_role("alert")).to_contain_text("상품을 찾을 수 없습니다.")
    record("stopped_product_is_hidden_and_detail_returns_404")

    for width, expected_columns in [(1440, 4), (768, 3), (390, 2), (320, 2)]:
        page.set_viewport_size({"width": width, "height": 900})
        for path in ["/", "/products", "/products/" + str(available["id"])]:
            page.goto(BASE + path, wait_until="networkidle")
            assert page.evaluate("document.documentElement.scrollWidth <= innerWidth"), (
                path,
                width,
                page.evaluate("document.documentElement.scrollWidth"),
            )
            if path == "/products":
                columns = page.locator(".product-grid").evaluate(
                    "(el) => getComputedStyle(el).gridTemplateColumns.split(' ').length"
                )
                assert columns == expected_columns, (width, columns)
            if path.startswith("/products/") and width == 390:
                page.locator("#main").evaluate("(element) => element.blur()")
                page.screenshot(path=str(ARTIFACTS / "detail-390.png"), full_page=True)
                REPORT["screenshots"].append(str(ARTIFACTS / "detail-390.png"))
        if width in (1440, 768, 390, 320):
            page.goto(BASE + "/", wait_until="networkidle")
            page.locator("#main").evaluate("(element) => element.blur()")
            page.screenshot(
                path=str(ARTIFACTS / ("home-" + str(width) + ".png")),
                full_page=True,
            )
            REPORT["screenshots"].append(str(ARTIFACTS / ("home-" + str(width) + ".png")))
            page.goto(BASE + "/products", wait_until="networkidle")
            page.locator("#main").evaluate("(element) => element.blur()")
            page.screenshot(
                path=str(ARTIFACTS / ("products-" + str(width) + ".png")),
                full_page=True,
            )
            REPORT["screenshots"].append(str(ARTIFACTS / ("products-" + str(width) + ".png")))
    record("responsive_1440_768_390_320_no_horizontal_overflow_and_4_3_2_columns")

    image_path = available["imageUrl"]
    expected_image_404s.add(BASE + image_path)
    page.route("**" + image_path, lambda route: route.fulfill(status=404, body="missing image test"))
    page.goto(BASE + "/products/" + str(available["id"]), wait_until="networkidle")
    expect(
        page.get_by_role("img", name=available["name"] + " 이미지 준비 중", exact=True)
    ).to_be_visible()
    page.unroute("**" + image_path)
    record("broken_product_image_uses_fallback")

    missing = page.goto(BASE + "/products/9223372036854775807", wait_until="networkidle")
    assert missing is not None
    expect(page.get_by_role("alert")).to_contain_text("상품을 찾을 수 없습니다.")
    record("missing_product_404_error_ui")

    assert not page_errors, page_errors
    assert not image_failures, image_failures
    REPORT["page_errors"] = page_errors
    REPORT["image_failures"] = image_failures
    REPORT["api_responses"] = api_responses
    REPORT["complete"] = True
    (ARTIFACTS / "report.json").write_text(json.dumps(REPORT, ensure_ascii=False, indent=2) + "\n")
    print(json.dumps({"complete": True, "checks": REPORT["checks"], "product_count": len(products), "image_count": len(REPORT["image_urls"]), "screenshots": REPORT["screenshots"], "page_errors": len(page_errors), "image_failures": len(image_failures)}, ensure_ascii=False))
    browser.close()
