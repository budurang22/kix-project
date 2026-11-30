-- KIX 개발용 샘플 정리: 샘플 상품 논리 삭제, 브랜드 표기 정리
-- NOTE: 물리 삭제는 하지 않는다. 재실행해도 결과가 같다.

SET NAMES utf8mb4;

START TRANSACTION;

-- 1. 정리 대상 미리 확인 (3건이어야 한다)
SELECT id, name, status, is_deleted
FROM products
WHERE name IN ('[샘플] 덩크 로우', '[샘플] 에어포스 1', '[샘플] 삼바');

-- 2. 샘플 상품 논리 삭제
UPDATE products
SET is_deleted = 1
WHERE name IN ('[샘플] 덩크 로우', '[샘플] 에어포스 1', '[샘플] 삼바')
  AND is_deleted = 0;

-- 3. 브랜드 표기 정리 (Adidas -> adidas)
UPDATE brands
SET name = 'adidas'
WHERE BINARY name = 'Adidas';

-- 4. 결과 확인
SELECT id, name, status, is_deleted
FROM products
ORDER BY id;

SELECT id, name
FROM brands
ORDER BY id;

-- 결과 확인 후 직접 실행: COMMIT;  (문제 있으면: ROLLBACK;)


