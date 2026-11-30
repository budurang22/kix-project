# 진행 상황

마지막 갱신: 2026-11-30 (프론트 실제 API 연동 PR 작업 기준. 아래 과거 인수인계 기록은 당시 상태다.)

## 2026-11-30 프론트 실제 API 연동

- 브랜치: `feature/frontend-api-integration`, worktree `/private/tmp/kix-frontend-api-integration`.
- 기존 `/private/tmp/kix-frontend-order-api`의 미커밋 주문·좋아요·리뷰·관리자 연동을 복사해 최신 develop(`98b9f5e`, 댓글 API #31 포함)에 통합했다. 원본 작업 폴더는 보존했다.
- 프론트: 주문 생성/내역/상세, 좋아요, 리뷰 작성/본인 수정/삭제/내 목록, 댓글 목록/작성/본인 수정/삭제, 관리자 상품/옵션/재고 CRUD를 실제 API에 연결했다. API 모드에서는 서버 데이터가 기준이고 mock 모드는 별도 체험으로 남겼다. 기존 승인 디자인과 메모리 JWT 정책을 유지했다.
- 검증: 단위 테스트 31개, lint, build 통과. 주문·관리자·리뷰/댓글 계약 기반 브라우저 테스트 3종 통과. 주문의 동일 키 재시도, 본인 권한, 댓글 CRUD, 관리자 stockDelta·브랜드 선택 유지, 모바일 오버플로를 확인했다.
- 실제 통합: 로컬 프론트 5188 → `https://kix.n-e.kr` 사용. 가입/로그인, 수량 1 주문과 같은 키 재전송(동일 주문 반환), 좋아요, 리뷰·댓글 CRUD, 마이페이지, 1440/390/320px 검증 통과. 브라우저 오류 0건. 회원 id=2·주문 id=1(상품 id=7, 수량 1)은 남고 테스트 좋아요·리뷰·댓글은 삭제했다.
- 확인 범위: 관리자 실제 쓰기는 ADMIN 자격 증명이 없어 미실행. 계약 기반 CRUD 테스트 및 배포 API의 401/403은 확인했다. 이번 작업은 프론트 PR이며 서버 배포는 수행하지 않는다.
- 학습 완료: 별도 이해도 검증은 수행하지 않았다.

## 0.0 구현 모드 인수인계 (2026-11-29, 가장 먼저 읽기)

- **모드**: 구현 모드(DEC-033). Claude가 `backend/`를 직접 구현·테스트하고 `commit`·`push`·`gh pr create --base develop`까지 한다. **PR 병합은 개발자가 한다.** 가드·권한 규칙을 바꾼 뒤에는 세션을 새로 시작해야 반영된다.
- **작업 위치**: 브랜치 `feature/order`, worktree `/Users/seok2/Desktop/kix/.claude/worktrees/order` (`develop` 병합 커밋 `f613f74`). 메인 폴더는 `develop`이다.
- **실제 코드 상태 (Git 대조, 2026-11-29)**
  - `feature/order`에는 개발자가 TDD로 쓴 주문 도메인 커밋 16개가 있고 `develop`에는 아직 병합되지 않았다. `Order`, `OrderStatus`, `OrderRepository`, `OrderService`(옵션 행 락, 락 이후 키 재확인, READ COMMITTED), 예외 3종, 테스트 6종(도메인·저장소·서비스·트랜잭션·동시 주문·같은 키 동시 요청). 가격 스냅샷, 재고 차감, 수량 검증, 판매 불가 거부, 멱등성(재전송 반환·다른 내용 충돌)이 들어 있다.
  - 이 브랜치에 Claude가 **웹 계층**을 추가했다(아래). 컨트롤러, DTO, Facade(UNIQUE 충돌 후 별도 트랜잭션 재조회), 주문 목록·상세, 주문 예외의 `ProblemDetail` 매핑.
  - DDL에는 `UNIQUE(member_id, idempotency_key)`가 이미 있다(`V1__init.sql`).
- **Claude가 직접 쓴 코드 (구현 모드, 2026-11-29)**: 신규 `OrderController`, `OrderFacade`, `OrderResult`, `OrderCreateRequest`, `OrderResponse`, `OrderNotFoundException`, `InvalidIdempotencyKeyException`, 수정 3개(`OrderService`는 `createOrder` 시그니처를 유지한 채 `placeOrder`·`findReplay`·`getMyOrders`·`getMyOrder` 추가, `OrderRepository`, `GlobalExceptionHandler`), 테스트 `OrderControllerTest`(MockMvc 12개), `OrderFacadeTest`(Mockito 13개), `OrderFacadeConcurrencyTest`(실제 MySQL 2개).
- **실제 실행 결과 (2026-11-29, Java 21, MySQL 8.4 컨테이너, 테스트 전용 DB `kix_test`, HikariCP 기본 풀 10)**
  - 전체 회귀 `cleanTest test`: **67개 통과**, 실패 0, 오류 0, skip 0.
  - 재고 10에 서로 다른 키 100건 동시: 성공 10, 재고 부족 90, 최종 재고 0, 주문 10건. 재고 1에 같은 키 10건(서비스): 주문 1건·같은 주문번호·재고 0. Facade로 같은 시나리오: 201 1건 + 200 9건.
  - **같은 키를 서로 다른 옵션으로 동시 요청**: 주문 1건, 진 쪽 409, 진 쪽 옵션 재고 유지. 5회 반복 모두 통과하고 매 회 UNIQUE 충돌이 실제로 발생해 "롤백 → 별도 트랜잭션 재조회" 경로를 실제 MySQL에서 확인했다.
  - 실서버 HTTP 25/25 통과(`localhost:8081`, `kix_test`): 401, 400 3종, 201, 200 재전송, 409 3종, 404, 목록·상세·타인 404, 재고 1개에 30건 동시(201 1건, `OUT_OF_STOCK` 29건).
  - 개발 DB `kix`는 테스트 전후 `brands=3 products=16 options=96 members=5 orders=0`으로 동일했다.
  - 정정: 로그인 `expiresIn`은 **3600(초)** 이다(코드의 `getExpirationMinutes()`가 `분×60`을 반환). 실서버 검증이 잡은 계약 문서의 오류이며 서버 코드는 바꾸지 않았다. 메서드 이름이 오해를 부르니 마감 후 정리를 권한다.
- 협업 공유 디렉터리(`/Users/seok2/Desktop/kix-collaboration/`): API 계약·상태·요청 파일로 Codex와 비동기 협업한다. 규칙은 그곳의 `README.md`.
- **규칙·문서 변경**: `CLAUDE.md` 1·2장, `.claude/rules/learning-mode.md` 안내, `docs/decisions.md` DEC-033, 가드 3개 파일(`guard.py`, `settings.json`, `test_guard.py`, 테스트 16개 통과), `docs/06-api-spec.md` 3.7·3.8장.
- **다음 순서**: 주문 PR(병합은 개발자) → 상품 공개 조회 정책(`STOPPED` 제외, 공개 11개) → 좋아요 → 리뷰 → 관리자 → 배포 준비(Dockerfile·Compose·Nginx·Actions·AWS 문서). P1은 배포 준비와 비교해 판단한다.
- **미검증**: 락 타임아웃 동작(`ORDER_LOCK_TIMEOUT` 503은 코드만 작성), 토큰의 회원이 삭제된 경우(500 가능, 회원 삭제 기능 없음), 배포 빌드, 외부 브라우저 접속.

## 0.1 상품 공개 조회 정책 (브랜치 `feature/product-policy`, 2026-11-29, DEC-034)

- **구현 (Claude 직접 작성, 구현 모드)**: 공개 목록·검색·상세는 `ON_SALE`이고 삭제되지 않은 상품만 반환한다. `STOPPED`는 목록에서 빠지고 상세는 404. 전체 품절 상품은 `ON_SALE`이면 계속 공개(`soldOut: true`). `ProductRepository.search`·`findByIdAndStatusAndDeletedFalse`, `ProductService.getProduct`. 관리자용 `findByIdAndDeletedFalse`는 남겼다.
- **선행 브랜치 의존**: 이 브랜치는 `feature/order`(주문 PR) 위에서 만들었다. **주문 PR을 먼저 병합**해야 한다.
- **실제 실행 결과**: 전체 회귀 69개 통과(`kix_test`, 기존 67 + 신규 2). 실서버 HTTP 10/10(공개 12 → 11건, `STOPPED` 없음, Superstar 상세 404, 전체 품절 1906R 공개). 개발 DB `kix`는 변경하지 않았다.
- **부수 수정**: `ProductRepositoryTest`가 실제 브랜드명 `NEW BALANCE`를 저장해 시드의 `New Balance`와 UNIQUE(대소문자 무시)에서 충돌했다. 시드가 있는 DB에서는 항상 실패하는 잠복 결함이어서 테스트 데이터 이름만 `TEST-NEW-BALANCE`로 바꿨다(단언은 그대로).
- **미검증**: 관리자 목록(판매 중지 상품 조회)은 관리자 기능 구현 때 만든다. 프론트가 `STOPPED`에 의존하는지는 Codex 확인 대기(FE-REQ-003).

## 0. 다음 세션 시작점 (먼저 읽기)

- **영역별 현황 (DEC-031)**
  - 백엔드(개발자 직접·Claude 멘토링): 인증과 **상품 조회 API(목록·상세) 병합 완료**(PR #16). 주문 도메인은 착수 전.
  - 프론트엔드(Codex 전담, Claude는 읽기 전용): 커밋 이력으로 확인되는 병합 PR은 #6(`feature/frontend-init`), #14(`feature/frontend-quality`), #15(`feature/frontend-size-mm`). `frontend/src`에 products·orders·admin 기능 디렉터리가 있다. **구현 수준과 실제 동작은 미확인**(읽기 전용으로 파일·커밋만 확인함).
  - 디자인(ChatGPT): 컨셉 방향만 승인, 화면별 시안·로고·이미지 없음 (`design/approved.md`).
  - 통합(API 연동 검증): 계약 기준은 `docs/06-api-spec.md` 3장. 프론트가 옵션 필드를 `sizeMm`으로 맞춘 커밋(`b508912`)은 확인했다. 프론트와 실제 백엔드를 붙여 동작을 확인한 기록은 없다(미확인).
- **현재 작업 디렉터리 브랜치**: 2026-11-28 확인 시 `develop`(`1e96d7d`, 원격과 동기화). 백엔드 작업과 Codex 작업은 작업 디렉터리를 분리한다.

- **현재 개발 단계**: 백엔드 — 인증과 상품 조회 API 병합 완료. 다음은 주문 도메인(`domain/order`, 아직 없음).
- **협업**: ChatGPT(디자인·기획 교차 검토)와 병행한다(DEC-030). 디자인 컨셉은 방향만 승인(`design/approved.md` 4장), 화면별 시안은 전부 "시안 없음"이라 **시안을 기다리지 않고 백엔드를 계속한다**. 시안이 전달되면 `design/` 구조와 비교해 위치를 안내하고, 파일 이동·브랜치(`docs/design-system` 검토)·커밋은 개발자가 한다.
- 브랜치: 현재 `develop`(`1e96d7d`, 원격과 동기화). 병합된 백엔드 PR은 #16(`feature/product-api`)까지다. 진행 중인 백엔드 기능 브랜치는 없다. 다음 작업은 새 브랜치(예: `feature/order`)에서 시작한다(개발자가 직접 생성).
- **다음 작업**: 주문 생성(핵심 부분 TDD: 재고 차감, 가격 스냅샷, 멱등성, 동시성). 시작 전에 협의 대기 항목(아래, 3장)을 해소한다. 합의한 우선순위는 "백엔드 핵심 먼저, 프런트·배포는 마감 후"(추천안 A)이며 사용자의 최종 선택은 아직 받지 않았다(미확정). 마감 2026-11-30.
- **이력 주의**: docs PR #7(`docs/collab-rules`)이 base 오설정으로 `main`에 병합됐다가 PR #8로 `develop`에 반영했다. PR을 만들 때 base 브랜치가 `develop`인지 화면 상단에서 확인한다.
- 구현 완료(개발자 직접 작성, 테스트 17개 통과를 개발자가 실행해 보고함, 결과 파일로 확인):
  - DB: `V1__init.sql` 7개 테이블(DBeaver로 직접 실행), 로컬 MySQL 8.4.13 Compose
  - member: `Member`, `Role`, `MemberRepository`, 회원가입·로그인 API
  - product: `ProductOption.decreaseStock`(**TDD**, RED 5개 실패 → GREEN 5개 통과), `Brand`, `Product`, `ProductStatus`, Repository 3개 (엔티티 매핑 테스트는 구현 후 작성)
  - 인증: JWT 발급·검증(oauth2-resource-server, HS256, 60분, DEC-028), 401/403 핸들러, `/api/admin/**` ADMIN 전용, 임시 `GET /api/members/me`. 401/403은 `SecurityTest`(MockMvc 3개)로 고정
  - **상품 조회 API (PR #16, 구현 후 테스트 추가, TDD 아님)**: `GET /api/products`(brandId·keyword·page·size, 최신순 고정), `GET /api/products/{id}`(옵션 `sizeMm` 순). `ProductService`(`soldOut` 서버 계산, 옵션을 상품 id 목록으로 한 번에 조회), `PageResponse`, 404·400 `ProblemDetail`, 상품 GET만 공개 허용. 테스트 `ProductControllerTest` 3개·`ProductRepositoryTest` 2개 추가. 계약은 `docs/06-api-spec.md` 3장
  - 상품 조회 확인 상태: 개발자가 Postman으로 목록·브랜드 필터·키워드·페이징·상세·404·400이 기대대로라고 보고했고, `./gradlew cleanTest test`는 `BUILD SUCCESSFUL`이다(개발자 실행). `sizeMn` 오타를 일부러 넣었을 때 `ProductControllerTest`가 실패하는 것을 확인했다(22개 중 1개 실패 출력 확인). **목록 1회 호출 시 쿼리 3개(N+1 해소) 여부는 개발자의 로그 확인 결과를 아직 받지 못했다(미확인).**
  - 상품 조회 한계: `size` 상한(제안 100)과 `sort` 파라미터는 미적용. 좋아요 수·내 좋아요 여부는 좋아요 도메인 후 추가. MockMvc는 `/error` 이동을 흉내 내지 않아서, 400이 `/error`를 거치며 401로 바뀌던 문제는 실제 서버 실행에서만 보였고 핸들러 추가로 해소했다(Postman으로 400 확인)
- 확인 상태: Postman으로 가입 201·중복 409·입력 오류 400·로그인 200/401은 사용자가 예상대로라고 보고했다. **Bearer 토큰 실토큰 확인(없음 401, 정상 200, 위조 401, USER가 admin 403)은 사용자 결과 보고를 아직 받지 못했다(미확인).**
- 학습 완료로 보기 어려운 것: 구현은 끝났지만 면접형 이해도 확인 질문은 아직 하지 않았다(재고 차감 TDD, JWT·401/403 구분, 상품 조회의 N+1·`join fetch`·페이징 후 진행 권장).
- 미해결: 자동 테스트와 수동 시험이 같은 DB를 써서 `test@kix.com` 잔여 데이터로 `MemberRepositoryTest`가 한 번 실패했다(DEC-029, 배포 전 정리). `@Transactional` 테스트는 롤백되지만 Postman 가입 데이터는 남으므로 시험 후 `DELETE ...; COMMIT;`(DBeaver Manual 커밋 주의).
- 알려진 이력 흠: 커밋 `731b88a`의 메시지("Bearer 토큰 검증과 401/403")는 실제 내용(로그인·JWT 발급)과 다르다(병합된 이력이라 그대로 둠). Bearer 부분은 `6c6aac6`(PR #5).
- 로컬 실행: 터미널은 루트에서 `set -a; source .env; set +a` 후 `./gradlew cleanTest test`. IntelliJ 앱 실행은 실행 설정의 Environment variables에 `MYSQL_USER`·`MYSQL_PASSWORD`·`MYSQL_DATABASE`·`JWT_SECRET`이 필요하다(값은 `.env`, 채팅에 붙이지 않는다).
- 주문 직전 협의: 처리 순서 수정안(`design-revision-v1.2.md` 5.2.1), 재전송 응답 코드(최초 201·재전송 200), 타인 주문 404는 **2026-11-28 사용자 승인으로 확정**했다(DEC-032). 남은 것은 4.2 테스트 문서 읽기뿐이다(`@AutoConfigureMockMvc`는 `org.springframework.boot.webmvc.test.autoconfigure` 패키지임을 4.2.0 JAR에서 확인함). 격리 수준 지정·락 타임아웃 동작은 구현 시 공식 문서로 확인한다(미확인).
- 작업 방식 주의: 사용자는 터미널에 오류 로그를 붙여 넣으면 명령으로 실행되는 문제가 있었다("채팅에만 붙이기" 안내). 커밋·PR은 **한 번에 하나씩 결과를 확인**하며 진행한다(커밋 후 바로 PR로 가서 파일이 누락된 적 있음).

## 1. 현재 단계

AI 협업 환경과 공통 규칙 구성은 **마무리**했다. 신규 기술 도입은 중단했고(DEC-024) 개발을 시작한다.
**개발자가 직접 구현하는 학습 모드**(DEC-013)이며 핵심 주문 도메인에만 부분 TDD를 적용한다(DEC-023).
구현 완료: 최초 커밋(`b4fe499`), `develop`·`feature/project-init` 브랜치, GitHub Private 저장소 `kix-project` 연결과 첫 push (개발자가 직접 수행, 읽기 전용으로 확인). JDK 21 설정(학습 단계 3)과 IntelliJ(Spring Boot 마법사)로 백엔드 프로젝트 생성(학습 단계 4)을 마쳤고, Boot 빌드 성공을 확인했다(개발자 실행, 매니페스트로 검증). Boot 버전은 4.1.3으로 한 번 맞췄다가 **4.2.0으로 확정**했다(DEC-025). Lombok을 `build.gradle`에 추가했다(DEC-026). **로컬 MySQL Docker Compose(학습 단계 5) 완료**: `infra/docker-compose.yml`, mysql:8.4, `127.0.0.1:3306`, 볼륨 영속, 터미널에서 `SELECT VERSION()` 8.4.13과 `kix` DB 확인(개발자 실행). 기존 Homebrew MySQL과 이전 Docker 컨테이너(`mysql_db`)는 중지했다(DEC-027). 커밋·push는 확인 대기. 학습 완료: 없음. 백엔드 DB 연결 설정(학습 단계 6)은 `./gradlew cleanTest test` 성공으로 확인했다(`contextLoads` 통과, Hikari·JPA 기동). 다음은 **ERD/DDL**(학습 단계 7, 브랜치 `feature/db-schema`)이다. 마감은 2026-11-30이다.

## 2. 확정된 것 (DEC-024)

- 스택: Java 21, **Spring Boot 4.2.0**(DEC-025), Gradle Wrapper, MySQL 8.4 LTS, React·Vite·Tailwind·**React Router 7.x**·Axios, Docker·Compose·Nginx·EC2·GitHub Actions
- 인증: JWT 60분, Bearer, **React 메모리 저장**, Stateless, Refresh 제외, 401/403, CSRF 비활성화(쿠키 미사용 전제)
- DB·주문: `members`, `product_options`(사이즈별 재고), 옵션 단위 비관적 락, 멱등성, 가격 스냅샷 (승인 현황: `design-revision-v1.2.md`)
- 로컬: Boot IDE 실행, Vite, MySQL Compose(호스트 포트 `127.0.0.1`만) / 배포: GHCR·SSM 우선 검토, 일정 부족 시 이미지 등록 자동화 + 수동 배포
- Git: GitHub **Private**, 완료 후 Public 전환 여부 검토

## 3. 개발을 막지 않는 협의 대기 (구현 직전에 해당 단계에서)

| 항목 | 필요한 시점 |
| --- | --- |
| ~~Boot 버전~~ | 해소: 4.2.0 확정 (DEC-025). 4.2 기준 요구사항·관리 의존성은 `references.md` 9장 |
| ~~주문 처리 순서 수정안 (`design-revision-v1.2.md` 5.2.1)~~ | 해소: 확정 (DEC-032, 2026-11-28) |
| 브랜드 테이블 분리, `size_mm` 범위, 상품명·사이즈 스냅샷, 상태 초기값 | DDL 작성 직전 |
| ~~재전송 응답 코드(200/201), `ProblemDetail`·타인 주문 404~~ | 해소: 확정 (DEC-032, 2026-11-28) |
| ~~개발 순서(DEC-005)~~ | 해소: 개발 먼저, 배포는 마지막 (2026-11-28) |
| 4.2 테스트 문서 읽기 | 테스트 구현 직전 |
| 배포: SSM 요건, GHCR 인증, 도메인·HTTPS, EC2 사양(실측 후) | 배포 단계 |
| Flyway(보류), JWT 라이브러리 비교 | DDL / 인증 단계 |
| ~~Lombok 사용 여부~~ | 해소: 사용 (DEC-026), `build.gradle`에 개발자가 직접 추가 |
| 기존 EC2 2개 구성 설명 | 아무 때나 (`tech-stack.md` 11.2장 보정) |

## 4. 이전 세션에서 만든 개발 관련 파일 (처리 방침)

| 파일 | 방침 |
| --- | --- |
| `backend/.gitkeep`, `frontend/.gitkeep`, `infra/.gitkeep` | 프로젝트 생성 단계에서 **개발자가 직접 정리** |
| `.gitignore` | 유지. `.env`, `.env.*`를 무시하고 `!.env.example`만 예외 처리하도록 **개발자가 직접 수정** |
| `.env.example`, `README.md` | 유지. 첫 커밋 전에 개발자가 내용을 검토 |
| `design/` 아래 파일 | 참고 자료로 유지 |

## 5. 다음 작업

1. ~~시작 전 정리, 상품 조회 API~~: 완료 (PR #16)
2. (개발자) 이 문서 변경과 상품 조회 학습 기록을 `docs/*` 브랜치로 커밋·PR (base `develop`)
3. **주문 생성**(부분 TDD): 재고 차감, 가격 스냅샷, 멱등성, 동시성. 직전에 협의 대기 항목(3장) 해소
4. 핵심 기능 후 면접형 이해도 확인 질문(`learning-mode.md` 5장)
5. 시안 전달 시: 화면 상태를 `design/approved.md`에서 확인 → 프론트 초기 환경 구성(Vite·Tailwind, 시안 없이 가능)은 백엔드 핵심 이후
6. **배포는 마지막 단계** (DEC-005): 운영 Dockerfile·Compose, Nginx, EC2, GitHub Actions, HTTPS

## 6. 미해결 사항

- SessionStart hook은 `resume`에서 동작 확인(2026-11-28). `startup`·`clear`·`compact`, `/wrap-up`, Notion `ask`, `paths` 규칙은 미확인 (`ai-env-verification.md`)
- 원격 저장소: 최초 push가 `Repository not found`로 실패했으나 저장소 이름을 `kix-project`로 맞춰 해결 (2026-11-28 확인). 커밋 전 변경: `.claude/hooks/guard.py`(읽기 전용 `git check-ignore` 허용), `docs/ai-env-verification.md`, `docs/progress.md` — 별도 커밋 필요
- 공식 문서로 확인하지 못한 항목: `references.md` 7.5장, 8.1장
- 디자인 시안 제작·승인: 컨셉 방향만 승인(DEC-030), 화면별 시안·로고·이미지 원본은 ChatGPT 제작 대기 (`design/approved.md` 화면 상태 전부 "시안 없음")
- 이 문서 1장의 "다음은 ERD/DDL" 서술은 과거 기록이다. 현재 위치는 0장이 기준이다.
- 일정: 마감 2026-11-30까지 3일. 학습 목적을 우선하고 선택 기능부터 제외한다.
