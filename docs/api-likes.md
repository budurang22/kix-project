# 좋아요 API 계약 (2026-11-29, 구현 모드, 실서버 검증됨)

브랜치 `feature/like` (`feature/order` 위에서 작성). 인증은 모두 `Authorization: Bearer`. 오류 응답은 `ProblemDetail`.
`docs/06-api-spec.md`의 공통 규칙(페이지 형식, 오류 형식)을 따른다.

## 1. API

| Method | Path | 인증 | 성공 | 오류 |
| --- | --- | --- | --- | --- |
| PUT | `/api/products/{id}/likes` | 필요 | **204** (본문 없음) | 401, 404(없는 상품·판매 중지·삭제된 상품), 400(id가 숫자가 아님) |
| DELETE | `/api/products/{id}/likes` | 필요 | **204** (본문 없음) | 401, 404(없는 상품), 400 |
| GET | `/api/members/me/likes?page=0&size=20` | 필요 | **200** 페이지 응답 | 401 |
| GET | `/api/products/{id}` | 선택(공개) | 200, 기존 필드 + `likeCount`, `liked` | 404 |

- **멱등**: 같은 PUT을 반복하거나 동시에 보내도 항상 204이고 좋아요는 한 건만 남는다. 이미 취소한 상태의 DELETE도 204다.
- 판매 중지 상품에는 새로 좋아요를 누를 수 없지만(404), **이미 눌러 둔 좋아요는 취소할 수 있다**(204).
- 내 목록(`/api/members/me/likes`): **좋아요 최신순**, 공개 중인 상품(`ON_SALE`, 삭제되지 않음)만. 항목 필드는 상품 목록(`GET /api/products`)과 같다. `size`는 최대 100이고 `sort`는 무시한다.
- 상품 상세의 `likeCount`는 전체 회원의 좋아요 수, `liked`는 **내가 눌렀는지**다. 토큰이 없으면 `liked`는 항상 `false`다. 토큰이 있으면 공개 API여도 유효성이 검사된다(만료·위조 토큰은 401).

```json
GET /api/products/111  (Authorization 있음)
{ "id": 111, "name": "Dunk Low Panda", "...": "...", "options": [ ... ], "likeCount": 1, "liked": true }

GET /api/members/me/likes
{ "content": [ { "id": 112, "brandId": 14, "brandName": "Nike", "name": "Air Force 1 ’07", "price": 149000,
                 "imageUrl": "/images/products/nike/air-force-1-07.webp", "status": "ON_SALE", "soldOut": false } ],
  "page": 0, "size": 20, "totalElements": 2, "totalPages": 1 }
```

## 2. 구현 메모

- 등록은 MySQL `INSERT IGNORE`(`ProductLikeRepository.insertIgnore`)로 한다. 중복·동시 요청에서 예외 없이 한 건만 남기려는 선택이다. `INSERT IGNORE`는 중복 외의 오류도 경고로 바꿀 수 있어서, 호출 전에 상품이 공개 중인지 서비스에서 먼저 확인한다.
- `ProductLike` 엔티티는 복합 키(`member_id`, `product_id`)의 **읽기 전용 매핑**이다(목록 조회용).
- 상품 상세의 좋아요 정보는 `ProductService`를 바꾸지 않고 `ProductController`에서 합친다(두 번의 조회).

## 3. 알려진 한계

- **좋아요 시각 정밀도**: `product_likes.created_at`이 `DATETIME`(초 단위)이라, 한 회원이 같은 초 안에 두 상품에 좋아요를 누르면 시각이 같아져 순서가 상품 id 내림차순으로 정해진다. 실제 사용에서는 드물고, 정밀도를 높이려면 스키마 변경(`DATETIME(3)`)이 필요해 이번 범위에서는 하지 않았다.
- 좋아요를 누른 상품이 나중에 판매 중지되면 `likeCount`에는 계속 포함되고 내 목록에서는 빠진다.

## 4. 실제 테스트 결과 (2026-11-29, `kix_test`, Java 21, MySQL 8.4)

- 전체 회귀 **76개 통과**(기존 67 + 좋아요 9). 좋아요 테스트: `LikeControllerTest` 7(멱등 등록, 합산, 멱등 취소, 401, 404·판매 중지, id 형식 400, 내 목록 순서·판매 중지 제외·타 회원 분리), `LikeConcurrencyTest` 2(같은 회원 20건 동시 → 한 건, 서로 다른 회원 20명 동시 → 정확히 20건).
- 실서버 HTTP **15/15 통과**(`localhost:8082`, 시드 데이터): 위 시나리오와 같은 회원의 20건 동시 PUT(모두 204, 1건).
- 개발 DB `kix`는 사용하지 않았다.

## 5. 함께 들어간 변경

기존 `ProductRepositoryTest`의 브랜드 이름 `NEW BALANCE`를 `TEST-NEW-BALANCE`로 바꿨다. 개발 시드의 `New Balance`와 UNIQUE(대소문자 무시)가 충돌해, 시드가 있는 DB에서 항상 실패하던 테스트다. `feature/product-policy`에도 **똑같은 수정**이 있어 병합 시 충돌하지 않는다.
