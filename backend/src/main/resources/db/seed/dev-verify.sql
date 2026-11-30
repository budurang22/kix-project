-- KIX 개발용 시드 검증: 조회 전용 (데이터를 변경하지 않는다)

-- 1. 전체 건수 (기대: 3, 16, 12, 96, 1)
SELECT (SELECT COUNT(*) FROM brands)                        AS brands,
       (SELECT COUNT(*) FROM products)                      AS products,
       (SELECT COUNT(*) FROM products WHERE is_deleted = 0) AS visible_products,
       (SELECT COUNT(*) FROM product_options)               AS options,
       (SELECT COUNT(*) FROM brands WHERE BINARY               name = 'adidas') AS adidas_lower;

-- 2. 노출 상품별 옵션 수와 재고 (기대: 12행, 모두 option_count = 8)
SELECT p.id,
       b.name                    AS brand,
       p.name,
       p.status,
       COUNT(o.id)               AS option_count,
       COALESCE(SUM(o.stock), 0) AS total_stock
FROM products p
         JOIN brands b ON b.id = p.brand_id
         LEFT JOIN product_options o ON o.product_id = p.id
WHERE p.is_deleted = 0
GROUP BY p.id, b.name, p.name, p.status
ORDER BY b.name, p.name;

-- 3. 이상 데이터 점검 (기대: 모두 0)
SELECT (SELECT COUNT(*)
        FROM products p
        WHERE p.is_deleted = 0
          AND NOT EXISTS (SELECT 1 FROM product_options o WHERE o.product_id = p.id)) AS visible_without_options,
       (SELECT COUNT(*) FROM product_options WHERE stock < 0)                         AS negative_stock,
       (SELECT COUNT(*) FROM product_options WHERE size_mm NOT BETWEEN 150 AND 350)   AS bad_size,
       (SELECT COUNT(*) FROM products WHERE image_url IS NULL AND is_deleted = 0)     AS visible_without_image;