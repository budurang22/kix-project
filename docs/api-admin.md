# 관리자 상품 관리 API 계약 (2026-11-29, 구현 모드, 실서버 검증됨)

브랜치 `feature/admin-product` (`feature/order` 위에서 작성). 인증은 `Authorization: Bearer`이고 **ADMIN 역할만** 호출할 수 있다.
일반 회원은 **403**, 토큰이 없으면 **401**이다. 오류 응답은 `ProblemDetail`이며 업무 오류는 `code`로 구분한다.
`docs/06-api-spec.md`의 공통 규칙(페이지 형식, 오류 형식)을 따른다.

## 1. 정책

- **관리자 계정은 공개 가입으로 만들 수 없다.** 가입 API는 항상 `USER`만 만든다. 관리자는 DB의 `members.role`을 직접 `ADMIN`으로 바꿔서 만든다.
- 상품은 **논리 삭제만** 한다(`is_deleted`). 행·옵션·주문 이력은 그대로 남는다(물리 삭제 없음). 이미 삭제된 상품은 모든 관리자 API에서 404다.
- **옵션은 삭제하지 않는다.** 주문이 옵션을 참조하므로, 판매를 멈추려면 재고를 0으로 둔다.
- 사이즈는 150~350mm, 재고는 0 이상, 가격은 1 이상(DB CHECK와 같음). 이미지는 **업로드가 아니라 URL 문자열**만 받는다.
- **상품명은 보이는 글자가 하나 이상** 있고 200자 이하여야 한다. ASCII 공백뿐 아니라 EM SPACE(U+2003)·전각 공백(U+3000)·NBSP(U+00A0)·제로폭 공백(U+200B)만 있는 이름은 **등록·수정 모두 400**이다(공통 규칙 `VisibleText`, 요청 검증과 도메인 검증이 같은 기준). 글자 사이의 유니코드 공백이나 이모지는 허용한다.
- 도메인 규칙 위반이 요청 검증을 통과해 들어와도 처리되지 않은 예외(500)가 되지 않고 **400 `INVALID_PRODUCT_REQUEST`** 로 응답한다. (리뷰 PR #26 지적과 같은 유형의 결함을 이 브랜치에서도 확인해 병합 전에 고쳤다. 수정 전에는 ` `뿐인 이름으로 등록하면 이름이 빈 상품이 **201로 저장**되고, 수정하면 500이었다.)
- 재고 변경은 주문(재고 차감)과 **같은 옵션 행 락**(`PESSIMISTIC_WRITE`)을 잡고 `READ COMMITTED`로 처리해 서로 경쟁해도 정합성을 지킨다.

## 2. API

| Method | Path | 성공 | 오류 |
| --- | --- | --- | --- |
| POST | `/api/products` | **201** 관리자 상품 상세 | 400, 404 `BRAND_NOT_FOUND`, 401, 403 |
| PATCH | `/api/products/{id}` | **200** 관리자 상품 상세 | 400, 404(없거나 삭제된 상품·`BRAND_NOT_FOUND`), 401, 403 |
| DELETE | `/api/products/{id}` | **204** (논리 삭제) | 404(이미 삭제 포함), 401, 403 |
| POST | `/api/products/{id}/options` | **201** 옵션 | 400, **409 `OPTION_ALREADY_EXISTS`**, 404, 401, 403 |
| PATCH | `/api/products/{id}/options/{optionId}` | **200** 옵션 | 400, **409 `OPTION_ALREADY_EXISTS`**, **409 `STOCK_CANNOT_BE_NEGATIVE`**, 404, 401, 403 |
| GET | `/api/admin/products?brandId=&status=&keyword=&page=0&size=20` | **200** 페이지(판매 중지 포함, 삭제 제외, 최신순) | 400(status 값 오류), 401, 403 |
| GET | `/api/admin/products/{id}` | **200** 관리자 상품 상세(판매 중지 포함) | 404, 401, 403 |
| GET | `/api/brands` | **200** `[ { "id", "name" } ]` (공개) | |

### 요청

- 상품 등록 `POST /api/products`: `{ "brandId": 73, "name": "...", "price": 159000, "description"?, "imageUrl"?, "status"?: "ON_SALE"|"STOPPED", "options"?: [ { "sizeMm": 270, "stock": 3 } ] }`. `status`를 생략하면 `ON_SALE`, 옵션은 최대 30개이고 같은 사이즈를 중복해서 보내면 400이다.
- 상품 수정 `PATCH /api/products/{id}`: 바꿀 항목만 보낸다(`brandId`, `name`, `price`, `description`, `imageUrl`, `status`). **하나도 없으면 400**이다. `description`·`imageUrl`은 **빈 문자열이면 값이 지워진다.** 판매 상태(`status`)도 여기서 바꾼다.
- 옵션 추가 `POST .../options`: `{ "sizeMm": 270, "stock": 4 }`
- 옵션 수정 `PATCH .../options/{optionId}`: 아래 중 하나 이상을 보낸다.
  - `stock`: 재고를 그 값으로 **정한다**(실사 후 맞추기). 같은 시각의 주문 수량을 덮어쓸 수 있다.
  - `stockDelta`: 입고(+)·출고(-) 수량만큼 **늘리거나 줄인다**. 결과가 0 미만이면 409 `STOCK_CANNOT_BE_NEGATIVE`. **운영 중 입출고는 이쪽을 권한다**(주문과 경쟁해도 최종 재고 = 초기 + 입고 − 판매 수량).
  - `sizeMm`: 사이즈 변경(같은 상품에 이미 있는 사이즈면 409).
  - `stock`과 `stockDelta`를 함께 보내면 400이다.

### 응답

```json
201 POST /api/products
{ "id": 580, "brandId": 73, "brandName": "Nike", "name": "관리자 검증 상품", "price": 123000, "description": "검증용", "imageUrl": null,
  "status": "ON_SALE", "soldOut": false, "totalStock": 3,
  "options": [ { "id": 896, "sizeMm": 260, "stock": 0 }, { "id": 895, "sizeMm": 270, "stock": 3 } ] }

200 GET /api/admin/products
{ "content": [ { "id": 580, "brandId": 73, "brandName": "Nike", "name": "관리자 검증 상품", "price": 123000, "imageUrl": null,
                 "status": "STOPPED", "optionCount": 2, "totalStock": 3, "soldOut": false } ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }

409 { "detail": "이 상품에 같은 사이즈의 옵션이 이미 있습니다.", "status": 409, "title": "Conflict", "code": "OPTION_ALREADY_EXISTS" }
409 { "detail": "재고는 0 미만이 될 수 없습니다.", "status": 409, "title": "Conflict", "code": "STOCK_CANNOT_BE_NEGATIVE" }
```

- `soldOut`·`totalStock`은 옵션 재고 합계로 서버가 계산한다. 옵션이 없으면 `soldOut: true`다.

## 3. 권한 설정

`SecurityConfig`에 경로·메서드별로 ADMIN을 요구한다: `POST /api/products`, `POST /api/products/*/options`, `PATCH /api/products/**`, `DELETE /api/products/*`, `/api/admin/**`. `GET /api/products/**`와 `GET /api/brands`는 공개다. 같은 경로 아래의 일반 회원 기능(`/api/products/{id}/likes`, `/api/products/{id}/reviews`)은 ADMIN으로 막히지 않도록 `*`로 정확히 한 단계만 매칭하게 했다.

## 4. 구현 메모

- 관리자 조회는 별도 저장소(`AdminProductRepository`)다. 공개 조회 정책(`ON_SALE`만, DEC-034)이 바뀌어도 관리자 조회가 영향받지 않게 하고 다른 기능 브랜치와 충돌하지 않게 하려는 선택이다.
- 관리자 전용 예외 처리는 `AdminExceptionHandler`(별도 `@RestControllerAdvice`)다. `GlobalExceptionHandler`를 건드리지 않는다.
- 규칙은 도메인 객체에 있다: `Product.update/changeStatus/markDeleted`, `ProductOption.changeStock/adjustStock/changeSize`.

## 5. 알려진 한계

- **`stock`(정하기)은 같은 시각의 주문 수량을 덮어쓸 수 있다**(락 덕분에 데이터가 깨지지는 않지만 업무상 판매분이 사라진 것처럼 보일 수 있다). 운영 중에는 `stockDelta`를 쓴다.
- 옵션 삭제, 브랜드 등록·수정, 이미지 업로드는 범위 밖이다.
- 이 브랜치는 공개 조회 정책(DEC-034) 변경 전 기준이라, 병합 전에는 판매 중지 상품이 공개 목록에도 나온다. 병합 후에는 공개에서 빠지고 관리자 목록에서만 보인다.

## 6. 실제 테스트 결과 (2026-11-29, `kix_test`, Java 21, MySQL 8.4)

- **유니코드 공백 결함 수정 후 전체 회귀 94개 통과**(기존 67 + 관리자 27). 수정 전에는 `invisibleWhitespaceNameIsRejected`가 `Status expected:<400> but was:<201>`로 실패(RED)했고 수정 후 통과(GREEN)했다.
- (첫 구현 시점) 전체 회귀 **86개 통과**(기존 67 + 관리자 19). `AdminProductControllerTest` 10(403·401, 옵션 포함 등록, 판매 중지 등록, 입력 검증과 404, 수정, 논리 삭제와 주문 이력 보존, 옵션 추가, 옵션 수정과 재고 규칙, 관리자 목록, 공개 브랜드 목록), `ProductAdminDomainTest` 7(DB 없음), `AdminStockConcurrencyTest` 2(실제 MySQL).
- **주문과 관리자 재고 변경 동시 실행(T-07)**: ① 주문 20건 + 입고 +3 열 번 → 최종 재고 = 50 + 30 − 20 = 60, ② 재고 3에 주문 10건 + 입고 +2 → 판매 3~5건, 최종 재고 = 5 − 판매 수량, 음수 없음. **5회 반복 모두 통과.**
- 실서버 HTTP **23/23 통과**(`localhost:8082`, 시드 데이터, 관리자는 `kix_test`의 가입 계정을 SQL로 `ADMIN`으로 바꿔 실제 로그인 토큰 사용): 403·401, 등록, 옵션 추가·중복, 입고·출고·음수 거부·0으로 정하기, 재고 0 주문 `OUT_OF_STOCK`, 판매 중지·재개, 주문 10건과 입고 10건 동시(최종 재고 = 5 + 입고 − 판매), 논리 삭제 후 공개·관리자 404와 주문 이력 보존.
- DB로 확인: 삭제된 상품의 행(`is_deleted=1`)·옵션 3개·주문 11건이 남아 있다.
- 개발 DB `kix`는 사용하지 않았다.

## 7. 함께 들어간 변경

기존 `ProductRepositoryTest`의 브랜드 이름 `NEW BALANCE`를 `TEST-NEW-BALANCE`로 바꿨다(시드의 `New Balance`와 UNIQUE 충돌). `feature/product-policy`·`feature/like`·`feature/review`에도 **똑같은 수정**이 있어 병합 시 충돌하지 않는다.
