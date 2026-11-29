-- KIX 개발용 시드 : 브랜드, 상품, 옵션
-- NOTE: 재실행해도 기존 데이터를 덮어쓰지 않는다 (WHERE NOT EXISTS). COMMIT은 결과 확인 후 직접 실행한다.

SET NAMES utf8mb4;

START TRANSACTION;

-- 1. 브랜드
INSERT INTO brands (name)
SELECT v.name
FROM (SELECT 'Nike' AS name
      UNION ALL SELECT 'adidas'
      UNION ALL SELECT 'New Balance') AS v
WHERE NOT EXISTS (SELECT 1 FROM brands b WHERE b.name = v.name);

SELECT id, name FROM brands ORDER BY id;

-- 2. 상품
INSERT INTO products (brand_id, name, price, description, image_url, status)
SELECT b.id, v.name, v.price, v.description, v.image_url, v.status
FROM (
         SELECT 'Nike' AS brand_name, 'Dunk Low Panda' AS name, 139000 AS price, 'Nike Dunk Low Panda 스타일의 포트폴리오 데모 상품입니다.' AS description, '/images/products/nike/dunk-low-panda.webp' AS image_url, 'ON_SALE' AS status
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 149000, 'Nike Air Force 1 ’07 스타일의 포트폴리오 데모 상품입니다.', '/images/products/nike/air-force-1-07.webp', 'ON_SALE'
         UNION ALL SELECT 'Nike', 'Air Max 97', 219000, 'Nike Air Max 97 스타일의 포트폴리오 데모 상품입니다.', '/images/products/nike/air-max-97.webp', 'ON_SALE'
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 259000, 'Nike Jordan 1 High 스타일의 포트폴리오 데모 상품입니다.', '/images/products/nike/jordan-1-high.webp', 'ON_SALE'
         UNION ALL SELECT 'New Balance', '2002R', 179000, 'New Balance 2002R 스타일의 포트폴리오 데모 상품입니다.', '/images/products/new-balance/2002r.webp', 'ON_SALE'
         UNION ALL SELECT 'New Balance', '990v6', 289000, 'New Balance 990v6 스타일의 포트폴리오 데모 상품입니다.', '/images/products/new-balance/990v6.webp', 'ON_SALE'
         UNION ALL SELECT 'New Balance', '530', 129000, 'New Balance 530 스타일의 포트폴리오 데모 상품입니다.', '/images/products/new-balance/530.webp', 'ON_SALE'
         UNION ALL SELECT 'New Balance', '1906R', 189000, 'New Balance 1906R 스타일의 포트폴리오 데모 상품입니다.', '/images/products/new-balance/1906r.webp', 'ON_SALE'
         UNION ALL SELECT 'adidas', 'Samba OG', 139000, 'adidas Samba OG 스타일의 포트폴리오 데모 상품입니다.', '/images/products/adidas/samba-og.webp', 'ON_SALE'
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 159000, 'adidas Gazelle Indoor 스타일의 포트폴리오 데모 상품입니다.', '/images/products/adidas/gazelle-indoor.webp', 'ON_SALE'
         UNION ALL SELECT 'adidas', 'Campus 00s', 129000, 'adidas Campus 00s 스타일의 포트폴리오 데모 상품입니다.', '/images/products/adidas/campus-00s.webp', 'ON_SALE'
         UNION ALL SELECT 'adidas', 'Superstar', 119000, 'adidas Superstar 스타일의 포트폴리오 데모 상품입니다.', '/images/products/adidas/superstar.webp', 'STOPPED') AS v
         JOIN brands b ON b.name = v.brand_name
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.brand_id = b.id AND p.name = v.name);

SELECT p.id, b.name AS brand, p.name, p.price, p.status, p.is_deleted
FROM products p JOIN brands b ON b.id = p.brand_id
ORDER BY p.id;

-- 3. 옵션
INSERT INTO product_options (product_id, size_mm, stock)
SELECT p.id, v.size_mm, v.stock
FROM (
         SELECT 'Nike' AS brand_name, 'Dunk Low Panda' AS product_name, 250 AS size_mm, 0 AS stock
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 255, 0
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 260, 0
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 265, 0
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 270, 10
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 275, 0
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 280, 0
         UNION ALL SELECT 'Nike', 'Dunk Low Panda', 285, 0
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 250, 4
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 255, 4
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 260, 4
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 265, 4
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 270, 4
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 275, 4
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 280, 3
         UNION ALL SELECT 'Nike', 'Air Force 1 ’07', 285, 3
         UNION ALL SELECT 'Nike', 'Air Max 97', 250, 0
         UNION ALL SELECT 'Nike', 'Air Max 97', 255, 0
         UNION ALL SELECT 'Nike', 'Air Max 97', 260, 0
         UNION ALL SELECT 'Nike', 'Air Max 97', 265, 0
         UNION ALL SELECT 'Nike', 'Air Max 97', 270, 1
         UNION ALL SELECT 'Nike', 'Air Max 97', 275, 0
         UNION ALL SELECT 'Nike', 'Air Max 97', 280, 0
         UNION ALL SELECT 'Nike', 'Air Max 97', 285, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 250, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 255, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 260, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 265, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 270, 5
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 275, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 280, 0
         UNION ALL SELECT 'Nike', 'Jordan 1 High', 285, 0
         UNION ALL SELECT 'New Balance', '2002R', 250, 4
         UNION ALL SELECT 'New Balance', '2002R', 255, 3
         UNION ALL SELECT 'New Balance', '2002R', 260, 3
         UNION ALL SELECT 'New Balance', '2002R', 265, 3
         UNION ALL SELECT 'New Balance', '2002R', 270, 3
         UNION ALL SELECT 'New Balance', '2002R', 275, 3
         UNION ALL SELECT 'New Balance', '2002R', 280, 3
         UNION ALL SELECT 'New Balance', '2002R', 285, 3
         UNION ALL SELECT 'New Balance', '990v6', 250, 0
         UNION ALL SELECT 'New Balance', '990v6', 255, 0
         UNION ALL SELECT 'New Balance', '990v6', 260, 0
         UNION ALL SELECT 'New Balance', '990v6', 265, 0
         UNION ALL SELECT 'New Balance', '990v6', 270, 3
         UNION ALL SELECT 'New Balance', '990v6', 275, 0
         UNION ALL SELECT 'New Balance', '990v6', 280, 0
         UNION ALL SELECT 'New Balance', '990v6', 285, 0
         UNION ALL SELECT 'New Balance', '530', 250, 5
         UNION ALL SELECT 'New Balance', '530', 255, 5
         UNION ALL SELECT 'New Balance', '530', 260, 5
         UNION ALL SELECT 'New Balance', '530', 265, 5
         UNION ALL SELECT 'New Balance', '530', 270, 5
         UNION ALL SELECT 'New Balance', '530', 275, 5
         UNION ALL SELECT 'New Balance', '530', 280, 5
         UNION ALL SELECT 'New Balance', '530', 285, 5
         UNION ALL SELECT 'New Balance', '1906R', 250, 0
         UNION ALL SELECT 'New Balance', '1906R', 255, 0
         UNION ALL SELECT 'New Balance', '1906R', 260, 0
         UNION ALL SELECT 'New Balance', '1906R', 265, 0
         UNION ALL SELECT 'New Balance', '1906R', 270, 0
         UNION ALL SELECT 'New Balance', '1906R', 275, 0
         UNION ALL SELECT 'New Balance', '1906R', 280, 0
         UNION ALL SELECT 'New Balance', '1906R', 285, 0
         UNION ALL SELECT 'adidas', 'Samba OG', 250, 3
         UNION ALL SELECT 'adidas', 'Samba OG', 255, 3
         UNION ALL SELECT 'adidas', 'Samba OG', 260, 3
         UNION ALL SELECT 'adidas', 'Samba OG', 265, 3
         UNION ALL SELECT 'adidas', 'Samba OG', 270, 2
         UNION ALL SELECT 'adidas', 'Samba OG', 275, 2
         UNION ALL SELECT 'adidas', 'Samba OG', 280, 2
         UNION ALL SELECT 'adidas', 'Samba OG', 285, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 250, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 255, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 260, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 265, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 270, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 275, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 280, 2
         UNION ALL SELECT 'adidas', 'Gazelle Indoor', 285, 1
         UNION ALL SELECT 'adidas', 'Campus 00s', 250, 2
         UNION ALL SELECT 'adidas', 'Campus 00s', 255, 2
         UNION ALL SELECT 'adidas', 'Campus 00s', 260, 1
         UNION ALL SELECT 'adidas', 'Campus 00s', 265, 1
         UNION ALL SELECT 'adidas', 'Campus 00s', 270, 1
         UNION ALL SELECT 'adidas', 'Campus 00s', 275, 1
         UNION ALL SELECT 'adidas', 'Campus 00s', 280, 1
         UNION ALL SELECT 'adidas', 'Campus 00s', 285, 1
         UNION ALL SELECT 'adidas', 'Superstar', 250, 3
         UNION ALL SELECT 'adidas', 'Superstar', 255, 3
         UNION ALL SELECT 'adidas', 'Superstar', 260, 3
         UNION ALL SELECT 'adidas', 'Superstar', 265, 3
         UNION ALL SELECT 'adidas', 'Superstar', 270, 2
         UNION ALL SELECT 'adidas', 'Superstar', 275, 2
         UNION ALL SELECT 'adidas', 'Superstar', 280, 2
         UNION ALL SELECT 'adidas', 'Superstar', 285, 2) AS v
         JOIN brands b ON b.name = v.brand_name
         JOIN products p ON p.brand_id = b.id AND p.name = v.product_name
WHERE NOT EXISTS (SELECT 1 FROM product_options o WHERE o.product_id = p.id AND o.size_mm = v.size_mm);

SELECT p.id, p.name, COUNT(o.id) AS option_count, COALESCE(SUM(o.stock), 0) AS total_stock
FROM products p LEFT JOIN product_options o ON o.product_id = p.id
GROUP BY p.id, p.name
ORDER BY p.id;

-- 결과 확인 후 직접 실행: COMMIT;
