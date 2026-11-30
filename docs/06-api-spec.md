# 06. API 명세서

> 출처: Notion "06. API 명세서" (v1.1 스냅샷, 2026-11-26 가져옴).
> 누락 API 보완과 옵션 기반 주문 요청 형식은 [design-revision-v1.2.md](design-revision-v1.2.md) 4장에 있다.
> 용어 변경(DEC-019): 내 정보 조회 API는 `GET /api/members/me`다. 회원 도메인 이름은 `member`로 통일했다.

## 1. REST API 초안

| Method | Path | 기능 |
| --- | --- | --- |
| POST | /api/auth/signup | 회원가입 |
| POST | /api/auth/login | 로그인 |
| GET | /api/products | 목록·검색 |
| GET | /api/products/{id} | 상세 |
| POST | /api/products | 관리자 등록 |
| PATCH | /api/products/{id} | 관리자 수정 |
| DELETE | /api/products/{id} | 논리 삭제 |
| GET/POST | /api/products/{id}/reviews | 리뷰 조회·작성 |
| PATCH/DELETE | /api/reviews/{id} | 리뷰 수정·삭제 |
| PUT/DELETE | /api/products/{id}/likes | 좋아요 등록·취소 |
| POST | /api/orders | 주문 생성 |
| GET | /api/orders | 내 주문 조회 |
| GET | /api/orders/{id} | 주문 상세 |

주문 요청: Idempotency-Key 헤더, JSON productOptionId 및 quantity(구현 계약은 3.8장). 최초 성공 201, 같은 키·같은 내용 재전송 200, 재고 부족 또는 키 충돌 409.

## 2. REST API 요청 및 처리 구조

![REST API 요청 및 처리 구조 (개념 참고용)](../design/references/notion-concept/kix-06.svg)

설계 초안 · 실제 구현 또는 측정 결과가 아님

## 3. 구현된 API 계약 (실제 코드 기준)

> 1~2장은 초안이다. 이 장은 **백엔드에 구현되어 확인된 API**만 적는다. 프론트(Codex)는 이 장의 JSON 필드 이름을 기준으로 연동한다.
> 확인 방법: 2026-11-28 Postman 수동 확인(개발자 보고)과 `ProductControllerTest`·`ProductRepositoryTest`(자동 테스트, 개발자 실행 통과). 브랜치 `feature/product-api`, 병합 전.

### 3.1 공통 규칙

- 인증: 상품 조회(`GET /api/products/**`)는 **공개**다. 토큰이 필요 없다.
- 오류 응답은 Spring `ProblemDetail` 형식이다.
  ```json
  { "title": "Not Found", "status": 404, "detail": "상품을 찾을 수 없습니다." }
  ```
- 페이지 번호(`page`)는 **0부터** 시작한다.
- 필드 이름은 camelCase다. 사이즈 필드는 `sizeMm`(밀리미터)이다.

### 3.2 GET /api/products (목록·검색)

요청 파라미터 (모두 선택)

| 이름 | 타입 | 기본값 | 설명 |
| --- | --- | --- | --- |
| brandId | number | 없음 | 브랜드 필터. 숫자가 아니면 400 |
| keyword | string | 없음 | 상품명에 포함된 글자 검색. 빈 값(`keyword=`)은 필터 없음으로 처리 |
| page | number | 0 | 페이지 번호 |
| size | number | 20 | 페이지 크기 |

- 삭제된 상품(`is_deleted`)은 목록에서 제외한다.
- **정렬은 최신순(id 내림차순)으로 고정**이다. `sort` 파라미터는 무시한다.
- **공개 조회는 판매 중(`ON_SALE`) 상품만 반환한다 (DEC-034, 2026-11-29 변경).** 판매 중지(`STOPPED`) 상품은 목록·검색·브랜드 필터·`totalElements`에서 모두 제외된다. 이전에는 `STOPPED`도 포함하고 `status`로 구분했다.
- **전체 품절 상품은 `ON_SALE`이면 계속 공개**하고 `soldOut: true`로 표시한다.

응답 200

```json
{
  "content": [
    {
      "id": 14,
      "brandId": 14,
      "brandName": "Nike",
      "name": "[샘플] 덩크 로우",
      "price": 139000,
      "imageUrl": null,
      "status": "ON_SALE",
      "soldOut": false
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 3,
  "totalPages": 1
}
```

| 필드 | 설명 |
| --- | --- |
| status | 공개 조회에서는 항상 `ON_SALE` (`STOPPED`는 응답에 나오지 않는다. 필드는 관리자 API를 위해 유지) |
| soldOut | 서버가 계산한다. **옵션이 없거나 모든 옵션 재고가 0이면 true**. `STOPPED`와는 별개 값이다 |
| imageUrl | 없으면 `null` |

### 3.3 GET /api/products/{id} (상세)

응답 200

```json
{
  "id": 14,
  "brandId": 14,
  "brandName": "Nike",
  "name": "[샘플] 덩크 로우",
  "price": 139000,
  "description": "샘플",
  "imageUrl": null,
  "status": "ON_SALE",
  "soldOut": false,
  "options": [
    { "id": 14, "sizeMm": 260, "stock": 3 },
    { "id": 15, "sizeMm": 270, "stock": 0 }
  ]
}
```

- `options`는 **`sizeMm` 오름차순**이다.
- 삭제된 상품, **판매 중지(`STOPPED`) 상품**, 없는 id는 모두 **404** (`ProblemDetail`). 어떤 이유인지 구분해서 알려주지 않는다.

### 3.4 오류 코드

| 상태 | 언제 | 비고 |
| --- | --- | --- |
| 400 | 파라미터 형식 오류 (예: `brandId=abc`) | `detail`은 고정 문구 |
| 404 | 없는 상품, 삭제된 상품, 판매 중지 상품 | 이유는 구분하지 않는다 |

### 3.5 아직 구현하지 않은 것 (프론트가 의존하면 안 됨)

- 상품 `size`의 **상한**(제안: 최대 100)은 적용하지 않았다. 설정하기 전까지 큰 값을 보내면 그대로 처리된다.
- `sort` 파라미터, 가격대·사이즈 필터
- 좋아요 수·내 좋아요 여부 (좋아요 도메인 구현 후 상세 응답에 필드 추가 예정)
- 관리자 상품 등록·수정·삭제, 옵션 추가·재고 변경, 리뷰 API
- Swagger/OpenAPI 문서

### 3.6 프론트 mock과 다른 점 (Codex 전달용)

`frontend/src/api/mocks/products.js`는 "확정된 백엔드 DTO가 아니다"라고 명시되어 있다. 실제 API와 이름이 다르므로 연동 시 아래처럼 맞춘다.

| 프론트 mock | 실제 API |
| --- | --- |
| `items` (목록 배열) | `content` |
| `brand` (문자열) | `brandId`(number), `brandName`(string) |
| 검색 파라미터 `query` | `keyword` |
| `id`가 문자열(`sample-1`) | `id`는 number |
| 응답에 없음 | `status`, `soldOut`, `imageUrl`, `page`, `size`, `totalElements` |

프론트가 이 이름을 바꾸고 싶으면 백엔드 변경이 필요하므로 개발자에게 요청으로 전달한다.

### 3.7 인증 응답 (2026-11-29 실서버 확인)

- `POST /api/auth/signup` → 201 `{ "id", "email", "nickname" }`. `POST /api/auth/login` → 200 `{ "accessToken", "tokenType": "Bearer", "expiresIn": 3600 }`.
- **`expiresIn`은 초 단위(3600 = 60분)** 이다. 코드의 `JwtTokenProvider.getExpirationMinutes()`가 이름과 달리 `분×60`(초)을 반환한다.
- `GET /api/members/me`는 `{ "id": "1", "role": "USER" }`처럼 **`id`가 문자열**이다.

### 3.8 주문 API (2026-11-29 실서버 HTTP 검증 25/25, 자동 테스트 67개 통과)

- 인증 필요(`Authorization: Bearer`). 가격은 서버가 계산하고 클라이언트 값은 받지 않는다.
- `POST /api/orders` — 헤더 `Idempotency-Key`(형식 `[A-Za-z0-9_-]{16,64}`, 회원별 유일, 한 번의 구매 시도 동안 재사용), 본문 `{ "productOptionId": 12, "quantity": 2 }`(`quantity` ≥ 1). 요청 본문은 `productId`가 아니라 **`productOptionId`** 다(1장 초안 정정, DEC-032).

| 상황 | 상태 | `code` |
| --- | --- | --- |
| 최초 성공 | 201 | |
| 같은 키·같은 내용(옵션·수량) 재전송 | 200 (기존 주문, 재고 재차감 없음) | |
| 같은 키·다른 내용 | 409 | `IDEMPOTENCY_KEY_CONFLICT` |
| 재고 부족 | 409 | `OUT_OF_STOCK` |
| 판매 중지·삭제된 상품 | 409 | `PRODUCT_NOT_AVAILABLE` |
| 없는 옵션 | 404 | `PRODUCT_OPTION_NOT_FOUND` |
| 키 헤더 없음 / 키 형식 오류 | 400 | `MISSING_HEADER` / `INVALID_IDEMPOTENCY_KEY` |
| 수량 < 1, `productOptionId` 없음 | 400 | 없음 |
| 토큰 없음·만료 | 401 | |
| 락 대기 시간 초과 | 503 | `ORDER_LOCK_TIMEOUT` (코드만 작성, **재현하지 못함**) |

성공 응답(201·200 공통): `{ "id": 72, "orderNumber": "ORD-20261129-992491BF", "productOptionId": 163, "productName": "Dunk Low Panda", "sizeMm": 270, "quantity": 2, "unitPrice": 139000, "totalPrice": 278000, "status": "ORDERED" }`

오류 응답 형태(실제): `{ "detail": "...", "status": 409, "title": "Conflict", "code": "OUT_OF_STOCK" }`. `type`·`instance`는 내려오지 않는다.

- `GET /api/orders` — 내 주문만 최신순, `page`(0부터)·`size`(기본 20, 최대 100), 응답은 3.2의 페이지 형식.
- `GET /api/orders/{id}` — 내 주문 200, **타인 주문과 없는 주문은 모두 404 `ORDER_NOT_FOUND`** (존재 숨김).
- 프론트 지침: 201과 200을 모두 성공으로 처리하고, 네트워크 오류·503은 같은 키로 재시도하며, 새 구매 시도에서만 새 키를 만든다.
- 공유 협업 디렉터리의 `API-CONTRACT.md`와 같은 내용이다. 둘이 다르면 이 문서를 기준으로 하고 즉시 맞춘다.
