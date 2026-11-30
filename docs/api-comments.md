# 리뷰 댓글 API 계약 (2026-11-30, 구현 모드, 실서버 검증됨)

브랜치 `feature/review-comment`. 인증은 `Authorization: Bearer`이고 오류 응답은 `ProblemDetail`이며 업무 오류는 `code`로 구분한다.
`docs/06-api-spec.md`의 공통 규칙(페이지 형식, 오류 형식)을 따른다. 요구사항 ID는 REV-02다.

## 1. 정책

- **작성은 로그인한 회원 누구나** 할 수 있다(리뷰와 달리 구매 이력은 보지 않는다).
- **수정·삭제는 본인 댓글만** 가능하다. 남의 댓글은 403이다. 관리자 삭제는 이번 범위가 아니다.
- **1단계 댓글만** 있다(대댓글 없음). 댓글 수에는 제한이 없다.
- 내용은 **보이는 글자가 하나 이상** 있고 **500자 이하**여야 한다. EM SPACE(U+2003)·전각 공백(U+3000)·NBSP(U+00A0)·제로폭 공백(U+200B)만 있는 내용은 **작성·수정 모두 400**이다(공통 규칙 `VisibleText`, 리뷰·관리자와 같은 기준). 앞뒤 공백은 잘라서 저장한다.
- 삭제는 **물리 삭제**다. **리뷰를 삭제하면 그 리뷰의 댓글도 함께 삭제된다**(DB `ON DELETE CASCADE`).
- 공개되지 않은 상품(판매 중지·삭제)의 리뷰에는 댓글을 쓰거나 조회할 수 없다. 없는 리뷰와 같이 **404 `REVIEW_NOT_FOUND`**다.
- 목록은 **오래된 순**(대화 순서)으로 고정이다. 이메일은 노출하지 않고 닉네임만 준다.

## 2. API

| Method | Path | 성공 | 오류 |
| --- | --- | --- | --- |
| POST | `/api/reviews/{reviewId}/comments` | **201** 댓글 | 400 `INVALID_COMMENT`/검증, 404 `REVIEW_NOT_FOUND`, 401 |
| GET | `/api/reviews/{reviewId}/comments?page=0&size=20` | **200** 페이지 (공개, 토큰이 있으면 `mine` 표시) | 404 `REVIEW_NOT_FOUND` |
| PATCH | `/api/comments/{commentId}` | **200** 댓글 (본인만) | 400, 403 `COMMENT_FORBIDDEN`, 404 `COMMENT_NOT_FOUND`, 401 |
| DELETE | `/api/comments/{commentId}` | **204** (본인만) | 403 `COMMENT_FORBIDDEN`, 404 `COMMENT_NOT_FOUND`, 401 |

요청 본문은 작성·수정 모두 `{ "content": "..." }`다. `size`는 최대 100이다.

### 응답

```json
201 POST /api/reviews/7/comments
{ "id": 1, "reviewId": 7, "nickname": "댓글A", "content": "저도 같은 생각이에요 😀",
  "createdAt": "2026-11-30T13:45:04.652091", "updatedAt": "2026-11-30T13:45:04.652091", "mine": true }

200 GET /api/reviews/7/comments
{ "content": [ { "id": 1, "reviewId": 7, "nickname": "댓글A", "content": "...", "createdAt": "...", "updatedAt": "...", "mine": false } ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }

403 { "detail": "본인이 작성한 댓글만 수정·삭제할 수 있습니다.", "status": 403, "title": "Forbidden", "code": "COMMENT_FORBIDDEN" }
404 { "detail": "댓글을 찾을 수 없습니다.", "status": 404, "title": "Not Found", "code": "COMMENT_NOT_FOUND" }
```

- `mine`은 조회한 사람이 쓴 댓글인지다. 토큰이 없으면 항상 `false`다.

## 3. 데이터베이스 (스키마 변경)

새 테이블 `review_comments`가 필요하다. DDL은 `backend/src/main/resources/db/migration/V2__review_comments.sql`이다.

- 컬럼: `id`, `review_id`(FK, `ON DELETE CASCADE`), `member_id`(FK), `content`(VARCHAR 500), `created_at`, `updated_at`
- 인덱스 `idx_review_comments_review_id (review_id, id)`: 리뷰별 목록을 오래된 순으로 읽을 때 정렬 없이 인덱스 순서로 읽는다.
- **자동으로 적용되는 곳**(Flyway를 쓰지 않아 파일을 추가하는 것만으로는 적용되지 않으므로 아래를 직접 연결했다):
  - **CI**: `.github/workflows/backend-ci.yml`이 V1 다음에 V2를 적용한다.
  - **새 배포 DB(빈 볼륨 첫 기동)**: `infra/docker-compose.prod.yml`이 `01-init.sql`(V1) → `02-review-comments.sql`(V2) → `03-seed.sh`(데모 시드) 순서로 초기화한다.
- **이미 운영 중인 DB에는 이 SQL을 직접 한 번 실행해야 한다.** 초기화 스크립트는 **빈 볼륨 첫 기동에서만** 실행되므로 재배포(`up -d --build`)만으로는 테이블이 생기지 않는다. 테이블 없이 새 백엔드를 띄우면 댓글 API만 500이 되고 나머지 기능은 영향이 없다.
- 새 마이그레이션(V3...)을 만들면 CI 워크플로와 Compose 마운트에 같은 방식으로 추가해야 한다.

### 서버(EC2) 적용 명령

```
cd ~/kix-project
docker compose -f infra/docker-compose.prod.yml --env-file .env exec -T mysql \
  sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < backend/src/main/resources/db/migration/V2__review_comments.sql
```

확인:

```
docker compose -f infra/docker-compose.prod.yml --env-file .env exec mysql \
  sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" -e "SHOW TABLES LIKE \"review_comments\";"'
```

## 4. 구현 메모

- 엔티티 `ReviewComment`가 내용 규칙을 직접 검증한다(`create`, `changeContent`). 규칙 위반은 `InvalidReviewCommentException`으로 던지고 `ReviewCommentExceptionHandler`가 400 `INVALID_COMMENT`로 응답한다.
- 예외 처리는 별도 `@RestControllerAdvice`다. 리뷰·전역 핸들러를 건드리지 않는다.
- 보안 설정은 `GET /api/reviews/*/comments`만 공개로 추가했다. 나머지는 `anyRequest().authenticated()`로 로그인이 필요하다.

## 5. 알려진 한계

- 관리자가 남의 댓글을 삭제하는 기능, 대댓글, 댓글 수(리뷰 목록에 표시)는 범위 밖이다.
- 리뷰 목록 응답에는 댓글 수가 없다. 화면은 댓글 목록 API를 따로 호출한다.

## 6. 실제 테스트 결과 (2026-11-30, `kix_test`, Java 21, MySQL 8.4)

- 전체 회귀 `cleanTest test`: **136개 통과**, 실패 0, 오류 0, skip 0 (기존 125 + 댓글 11).
- `ReviewCommentControllerTest` 11: 작성(구매 무관, 이메일 비노출), 검증(경계 500자), 목록(공개·오래된 순·`mine`·페이지), 본인 수정, 본인 삭제, **리뷰 삭제 시 댓글 연쇄 삭제**, 없는 리뷰·판매 중지 상품 404, 401, 유니코드 공백 400, 정상 유니코드 허용, 검증 우회 시 도메인 예외.
- 실서버 HTTP **24/24 통과**(`localhost:8083`): 401·400(빈 내용·유니코드 공백·501자)·404, 작성·목록·페이지·`mine`, 수정·삭제와 403·404, **동시 작성 20건 모두 201·저장 21건**, 리뷰 삭제 후 댓글 목록 404.
- **빈 DB에서 V1 → V2 → 시드를 순서대로 적용한 뒤 전체 회귀 136개 통과**(PR #31 검토 의견 반영, CI와 같은 조건). 테이블 8개가 만들어지고 `fk_review_comments_review_id`가 `ON DELETE CASCADE`임을 확인했다.
- **확인하지 못한 것**: Compose의 새 마운트(`02-review-comments.sql`, `03-seed.sh`)로 **실제 빈 볼륨 컨테이너를 띄운 검증**. 이 환경에서 `docker run`이 막혀 같은 SQL을 같은 순서로 임시 DB에 적용한 것으로 대신했다. 서버에서 빈 볼륨으로 처음 띄울 때 확인해야 한다.
- 개발 DB `kix`와 서버 DB에는 적용하지 않았다(테스트 전용 DB `kix_test`와 임시 DB `kix_init_check`에만 새 테이블을 만들었다).
