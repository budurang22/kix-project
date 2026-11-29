# 리뷰 API 계약 (2026-11-29, 구현 모드, 실서버 검증됨)

브랜치 `feature/review` (`feature/order` 위에서 작성). 인증은 `Authorization: Bearer`. 오류 응답은 `ProblemDetail`이며 업무 오류는 `code`로 구분한다.
`docs/06-api-spec.md`의 공통 규칙(페이지 형식, 오류 형식)을 따른다.

## 1. 정책 (REV-01)

- 리뷰는 **상품당 회원 1개**다 (DB `UNIQUE(member_id, product_id)`).
- **구매 이력이 있는 회원만** 쓸 수 있다: 이 상품의 옵션을 `ORDERED` 상태로 주문한 이력이 있어야 한다.
- 평점은 1~5 정수, 내용은 **보이는 글자가 하나 이상** 있고 1000자 이하다. 내용 앞뒤 공백은 잘라서 저장한다.
- **"보이는 글자"의 기준**(공통 규칙 `VisibleText`, 요청 검증과 도메인 검증이 같은 기준을 쓴다): ASCII 공백뿐 아니라 EM SPACE(U+2003)·전각 공백(U+3000)·NBSP(U+00A0)·제로폭 공백(U+200B) 같은 구분·서식·제어 문자만 있는 내용은 **작성과 수정 모두 400**이다. 글자 사이의 유니코드 공백이나 이모지는 허용한다.
- 도메인 규칙 위반이 요청 검증을 통과해 들어와도 처리되지 않은 예외(500)가 되지 않고 **400 `INVALID_REVIEW`** 로 응답한다(PR #26 리뷰 지적 반영).
- 수정·삭제는 **본인만** 한다(남의 리뷰는 403).
- **삭제는 물리 삭제**다. `reviews` 테이블에 삭제 플래그 컬럼이 없다. 삭제하면 같은 상품에 다시 쓸 수 있다.
- 리뷰 목록의 `nickname`만 노출한다. **이메일은 응답에 없다.**

### 문서 간 충돌과 해결

`docs/design-revision-v1.2.md` 160줄은 "사용자·리뷰 삭제는 MVP 범위 밖"이라고 쓰고, `02-feature-spec.md` REV-01("본인만 수정·삭제")과 API 목록(`PATCH/DELETE /api/reviews/{id}`)은 삭제를 포함한다. 2026-11-29 개발자 지시(P1-2: 본인 리뷰만 수정·삭제)가 가장 최신 결정이라 **삭제를 구현**했다. 160줄의 "삭제 범위 밖"은 논리 삭제를 `products`에만 둔다는 맥락으로 해석했다.

## 2. API

| Method | Path | 인증 | 성공 | 오류 |
| --- | --- | --- | --- | --- |
| GET | `/api/products/{id}/reviews?page=0&size=20` | 선택(공개) | **200** 페이지, 최신순 | 404(없는·판매 중지·삭제 상품), 400(id 형식) |
| POST | `/api/products/{id}/reviews` | 필요 | **201** 리뷰 | 401, 400, **403 `PURCHASE_REQUIRED`**, **409 `REVIEW_ALREADY_EXISTS`**, 404 |
| PATCH | `/api/reviews/{id}` | 필요 | **200** 리뷰 | 401, 400, **403 `REVIEW_FORBIDDEN`**, **404 `REVIEW_NOT_FOUND`** |
| DELETE | `/api/reviews/{id}` | 필요 | **204** | 401, 403 `REVIEW_FORBIDDEN`, 404 `REVIEW_NOT_FOUND` |
| GET | `/api/members/me/reviews?page=0&size=20` | 필요 | **200** 페이지, 최신순 | 401 |

- 요청 `POST`: `{ "rating": 5, "content": "정말 편해요" }` (둘 다 필수)
- 요청 `PATCH`: `{ "rating": 3 }` 또는 `{ "content": "..." }` 또는 둘 다. **하나도 없으면 400**이다. 보낸 항목만 바뀐다.
- 목록은 토큰 없이도 되지만, 토큰을 보내면 내 리뷰에 `mine: true`가 붙고 토큰 유효성이 검사된다(만료·위조는 401).
- `size`는 최대 100, `sort`는 무시한다(최신순 고정). 판매 중지가 된 상품의 내 리뷰는 `/api/members/me/reviews`에서는 계속 보이고 상품 리뷰 목록에서는 안 보인다.

```json
POST /api/products/107/reviews   Authorization: Bearer ...
{ "rating": 5, "content": "정말 편해요" }

201
{ "id": 22, "productId": 107, "productName": "530", "nickname": "리뷰buyer", "rating": 5, "content": "정말 편해요",
  "createdAt": "2026-11-29T13:47:25.287223", "updatedAt": "2026-11-29T13:47:25.287265", "mine": true }

409  { "detail": "이미 이 상품에 리뷰를 작성했습니다. 기존 리뷰를 수정해 주세요.", "status": 409, "title": "Conflict", "code": "REVIEW_ALREADY_EXISTS" }
403  { "detail": "이 상품을 구매한 회원만 리뷰를 작성할 수 있습니다.", "status": 403, "title": "Forbidden", "code": "PURCHASE_REQUIRED" }
```

- 시각(`createdAt`, `updatedAt`)은 서버 시간대의 ISO-8601 문자열이다(시간대 표기 없음).

## 3. 구현 메모

- 구매 이력 조회는 `ReviewRepository.hasPurchased`(JPQL, `Order`는 예약어와 겹치지 않도록 전체 이름 사용).
- 동시에 같은 리뷰가 들어오면 UNIQUE에 걸린 쪽은 `DataIntegrityViolationException`을 잡아 `REVIEW_ALREADY_EXISTS`(409)로 바꾼다.
- 리뷰 전용 예외 처리는 `ReviewExceptionHandler`(별도 `@RestControllerAdvice`)다. `GlobalExceptionHandler`를 건드리지 않아 다른 기능 브랜치와 충돌하지 않는다.
- 평균 평점·리뷰 수는 상품 응답에 넣지 않았다(요구 범위 밖).

## 4. 알려진 한계

- 구매한 상품이 나중에 판매 중지가 되어도 리뷰를 쓸 수 있다(삭제된 상품만 막는다). 구매 사실이 있으므로 허용한 판단이다.
- 주문이 취소되는 기능이 없어 `ORDERED`만 구매로 본다. 주문 취소가 생기면 이 조건을 다시 확인해야 한다.

## 5. 실제 테스트 결과 (2026-11-29, `kix_test`, Java 21, MySQL 8.4)

- **PR #26 리뷰 반영 후 전체 회귀 91개 통과**(기존 67 + 리뷰 24: 첫 구현 12 + 반영 12). 반영분은 `invisibleWhitespaceIsRejected`(PATCH·POST에 EM SPACE·전각 공백·NBSP·제로폭 공백, JSON 이스케이프 포함, 기존 내용 유지), `unicodeContentIsAllowed`, `domainRejectsEvenIfValidationIsBypassed`, 단위 테스트 `ReviewDomainTest` 4·`VisibleTextTest` 4·`ReviewExceptionHandlerTest` 1이다.
- (첫 구현 시점) 전체 회귀 **79개 통과**(기존 67 + 리뷰 12). `ReviewControllerTest` 11(작성, 비구매자 403, 중복 409, 입력 검증 400, 공개 목록·mine·페이징, 부분 수정, 남의 리뷰 403·없는 리뷰 404, 삭제 후 재작성, 내 목록, 401, 없는 상품 404), `ReviewConcurrencyTest` 1(같은 회원 10건 동시 작성 → 정확히 1건 저장, 9건 중복 예외).
- 실서버 HTTP **23/23 통과**(`localhost:8082`, 시드 데이터, 주문은 실제 주문 API로 준비): 구매자·비구매자 흐름, 수정·삭제 권한, 내 목록, 10건 동시 POST → 201 1건·409 9건·저장 1건.
- 개발 DB `kix`는 사용하지 않았다.

## 6. 함께 들어간 변경

기존 `ProductRepositoryTest`의 브랜드 이름 `NEW BALANCE`를 `TEST-NEW-BALANCE`로 바꿨다(시드의 `New Balance`와 UNIQUE 충돌). `feature/product-policy`·`feature/like`에도 **똑같은 수정**이 있어 병합 시 충돌하지 않는다.
