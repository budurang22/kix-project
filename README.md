<div align="center">

<img src="docs/assets/readme/banner.svg" width="100%" alt="KIX. — GET YOUR NEXT KICKS. / LIMITED SNEAKERS &amp; FASHION" />

**사이즈별 재고 정합성과 중복 주문 방지를 구현한 스니커즈 커머스**

개인 프로젝트 · AI 활용 개발

[Live Demo](https://kix.n-e.kr) · [Project Docs](#13-project-documentation) · [주문 처리 설계](#07-technical-challenges) · [검증 기록](docs/assets/readme/verification.md)

![Java](https://img.shields.io/badge/Java-21-111111?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-111111?style=flat-square&logo=springboot&logoColor=D5FA38)
![MySQL](https://img.shields.io/badge/MySQL-8.4-111111?style=flat-square&logo=mysql&logoColor=white)
![React](https://img.shields.io/badge/React-19.3.1-111111?style=flat-square&logo=react&logoColor=D5FA38)
![Docker](https://img.shields.io/badge/Docker-Compose-111111?style=flat-square&logo=docker&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-CI-111111?style=flat-square&logo=githubactions&logoColor=white)

</div>

## 02. Project Overview

**한정 수량 상품의 주문을 안전하게 처리하는 과정에 집중했습니다.** 상품 검색·사이즈 선택부터 주문 저장·재고 차감·중복 요청 처리까지 연결했습니다.

- **배경**: 신발·의류 판매 경험에서 출발해 브랜드, 사이즈, 재고가 구매 결정에 영향을 주는 커머스 도메인을 온라인으로 구현했습니다.
- **목표**: 옵션 단위 비관적 락과 트랜잭션으로 초과 판매를 막고, 멱등키로 재전송된 구매 요청을 한 주문으로 처리합니다.
- **기간**: 기획·개발 2026.11.26–11.30, README 검증·정리 2026.12.01. Git 최초 커밋은 11.27입니다.
- **범위**: 실제 결제·배송을 제공하지 않는 포트폴리오 데모입니다. 상품 이미지는 AI 생성 데모 에셋이며 공식 제품 사진이 아닙니다.

![KIX 메인 화면 — 기존 캡처 재사용](docs/assets/readme/home.webp)

*기존 메인 캡처를 재사용했습니다. 이번 작업의 운영 브라우저 재촬영은 환경 제한으로 미완료입니다. 아래 상품 목록·모바일은 과거 로컬 실API 검증 화면입니다. [이미지 출처](docs/assets/readme/verification.md#3-이미지-출처)*

**확인 기준: 2026.12.01 · main `57ebf06` / develop `9f6b240`**

| 구분 | 확인 범위 |
| --- | --- |
| 구현 완료 | 회원·인증, 상품 탐색, 주문, 좋아요·리뷰·댓글, 관리자 상품·옵션·재고 API 및 프론트 연결 |
| 테스트 완료 | 이번 프론트 31개·lint·build, 기존 MySQL 기반 Backend CI, 과거 계약 기반 브라우저·배포 API 검증 |
| 배포 확인 | [운영 URL](https://kix.n-e.kr) HTTPS 200, 공개 상품·상세·브랜드 조회, 관리자 무인증 401 |
| 미검증 | 이번 백엔드·브라우저 재실행, 운영 관리자 쓰기, AWS 내부 실행 상태·HTTPS 종료 설정 |

---

## 03. Core Features

아래 기능은 현재 main의 서버 API와 프론트 연결 코드가 구현되어 있습니다. **`api`가 기본 모드**이며 `VITE_PRODUCT_DATA_SOURCE=mock`은 별도 샘플 체험입니다. Mock 결과를 실제 서버 검증으로 집계하지 않습니다.

| 기능 | 구현 내용 | 검증 근거 |
| --- | --- | --- |
| 회원가입·로그인 | 이메일 중복 검사, BCrypt, JWT 발급, 내 정보 | 백엔드 테스트·과거 배포 API 검증 |
| 인증·인가 | Bearer JWT, USER/ADMIN, Stateless, 소유권 확인 | Security/Controller 테스트, 운영 무인증 401 |
| 상품 탐색 | 검색·브랜드 필터·페이징, 상세·사이즈·품절 표시 | 공개 API GET, 과거 로컬 실API 브라우저 검증 |
| 사이즈별 재고 | 옵션별 재고·주문 가능 수량, 음수 재고 거부 | 도메인·MySQL 동시성 테스트 |
| 주문 | 서버 금액 계산, 동일 키 재시도, 본인 내역·상세 | MySQL·MockMvc, 과거 배포 API 검증 |
| 좋아요 | 멱등 PUT/DELETE, 관심 상품 목록 | 동시성·Controller, 과거 배포 API 검증 |
| 리뷰·댓글 | 구매자 리뷰·상품당 1개, 댓글 페이징, 본인 수정·삭제 | Controller·동시성, 과거 배포 API 검증 |
| 관리자 | 상품 등록·수정·판매 중지·논리 삭제, 옵션 추가, `stockDelta` | 백엔드 CI·계약 기반 브라우저. 운영 쓰기 미검증 |

JWT는 프론트 메모리에만 저장하며 만료는 60분입니다. 새로고침하면 다시 로그인해야 합니다. Refresh Token, PG 결제, 배송, 장바구니, 주문 취소 API, 이미지 업로드는 구현 범위에 포함하지 않습니다.

<details>
<summary>상품 탐색·모바일 화면 — 과거 로컬 실API 캡처</summary>

![상품 목록 — 로컬 실API 검증 당시 화면](docs/assets/readme/products.webp)

<img src="docs/assets/readme/mobile.webp" width="300" alt="390px 모바일 메인 — 로컬 실API 검증 당시 화면" />

2026.11.29 디자인 검증 자료를 재사용했습니다. 현재 운영 화면의 새 캡처가 아니며, 당시 상세 화면은 주문 API 연결 전이어서 싣지 않았습니다. 인증 화면을 만들기 위한 운영 회원가입·주문·재고 변경은 수행하지 않았습니다.

</details>

---

## 04. Tech Stack

버전은 설정·lockfile·이미지 태그 기준입니다. 서버에 설치된 전체 런타임 버전을 의미하지 않습니다.

| 영역 | 실제 적용 기술 |
| --- | --- |
| Backend | Java **21**, Spring Boot **4.2.0**, Spring Security / OAuth2 Resource Server(JWT), Spring Data JPA / Hibernate, Bean Validation, Lombok |
| Build | Gradle Wrapper **9.9.2** |
| Frontend | React **19.3.1**, Vite **8.4.0**, Tailwind CSS **4.3.5**, React Router **7.18.7**, Axios **1.21.1** |
| Database | MySQL **8.4**, 수동 SQL 스키마 적용, Docker named volume |
| Infrastructure | Docker, Docker Compose, Nginx **1.28-alpine** 이미지, AWS EC2 단일 인스턴스 배포 구성 |
| CI | GitHub Actions, Ubuntu **24.04**, Temurin **21**, Node.js **24** |
| Testing | JUnit Jupiter, AssertJ, Mockito, MockMvc, `@DataJpaTest`, `@SpringBootTest`, 실제 MySQL, Node.js 내장 test runner, Python Playwright/Chromium |
| Collaboration | Git / GitHub, Claude Code, Codex, ChatGPT |

근거: [build.gradle](backend/build.gradle) · [package-lock.json](frontend/package-lock.json) · [백엔드 이미지](backend/Dockerfile) · [프론트 이미지](infra/frontend.Dockerfile). Flyway·Redis·Testcontainers·JaCoCo·Vitest는 현재 적용하지 않았습니다.

---

## 05. System Architecture

**저장소에서 확인되는 배포 단위는 EC2 한 대에 올리는 Compose 서비스 3개입니다.** 운영 HTTPS 접속은 확인했지만, 저장소 Nginx는 HTTP 80만 설정되어 있습니다. 점선 구간의 HTTPS 종료 주체와 AWS 내부 설정은 직접 확인하지 못했습니다.

```mermaid
flowchart TB
    U[사용자 브라우저] -->|HTTPS| D["kix.n-e.kr · 외부 접속 200 확인"]
    D -.->|"HTTPS 종료 위치·전달 경로 미확인"| N
    subgraph E["AWS EC2 · 저장소 배포 구성 기준"]
        subgraph C["Docker Compose 기본 네트워크"]
            N["frontend · Nginx :80"] -->|정적 파일| R[React SPA]
            N -->|"/api/ · HTTP"| B["backend · Spring Boot :8080"]
            B -->|JDBC| M["mysql · MySQL :3306"]
        end
        M --- V[(mysql-data volume)]
    end
```

- 브라우저의 같은 출처 `/api` 요청을 Nginx가 `backend:8080`으로 전달합니다.
- Vite 빌드 산출물은 Nginx가 제공하며, SPA 경로 새로고침은 `index.html`로 fallback합니다.
- Compose는 frontend의 80만 호스트에 게시합니다. 8080·3306은 내부 네트워크에서 통신합니다.
- 운영 응답은 `nginx/1.28.3`이지만, 이 정보만으로 TLS 종료 위치·EC2 사양·보안그룹·실행 컨테이너를 확정하지 않습니다.

구성 근거: [docker-compose.prod.yml](infra/docker-compose.prod.yml) · [Nginx](infra/nginx/default.conf). ALB·CloudFront·RDS·GHCR·SSM을 적용했다고 주장하지 않습니다.

---

## 06. Database Design

**상품 옵션이 재고의 기준이며, 주문은 구매 시점의 상품명·사이즈·가격을 보존합니다.** 실제 [V1 DDL](backend/src/main/resources/db/migration/V1__init.sql)·[V2 DDL](backend/src/main/resources/db/migration/V2__review_comments.sql) 기준 주요 컬럼 ERD입니다.

```mermaid
erDiagram
    members ||--o{ orders : places
    members ||--o{ product_likes : likes
    members ||--o{ reviews : writes
    members ||--o{ review_comments : writes
    brands ||--o{ products : owns
    products ||--o{ product_options : has
    products ||--o{ product_likes : receives
    products ||--o{ reviews : receives
    product_options ||--o{ orders : ordered_as
    reviews ||--o{ review_comments : contains
    members {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar role
    }
    brands {
        bigint id PK
        varchar name UK
    }
    products {
        bigint id PK
        bigint brand_id FK
        int price
        varchar status
        boolean is_deleted
    }
    product_options {
        bigint id PK
        bigint product_id FK
        smallint size_mm
        int stock
    }
    orders {
        bigint id PK
        varchar order_number UK
        bigint member_id FK
        bigint product_option_id FK
        varchar idempotency_key
        varchar product_name
        smallint size_mm
        int quantity
        int unit_price
        bigint total_price
    }
    product_likes {
        bigint member_id PK,FK
        bigint product_id PK,FK
    }
    reviews {
        bigint id PK
        bigint member_id FK
        bigint product_id FK
        tinyint rating
    }
    review_comments {
        bigint id PK
        bigint review_id FK
        bigint member_id FK
        varchar content
    }
```

| 실제 제약 | 설계 의도 |
| --- | --- |
| `UNIQUE(product_id, size_mm)` | 같은 상품의 사이즈 옵션 중복 방지 |
| `CHECK(stock >= 0)`, 사이즈 150–350mm | 재고·입력 범위의 DB 방어선 |
| `UNIQUE(member_id, idempotency_key)` | 회원별 구매 시도를 한 주문으로 제한 |
| `UNIQUE(order_number)` | 표시 주문번호 중복 방지 |
| `PRIMARY KEY(member_id, product_id)` — 좋아요 | 회원별 상품 좋아요 1건 |
| `UNIQUE(member_id, product_id)` — 리뷰 | 회원별 상품 리뷰 1건 |
| 댓글 `review_id` FK의 `ON DELETE CASCADE` | 리뷰 삭제 시 댓글 함께 삭제 |
| 주문 수량·단가·총액 CHECK | 수량 ≥ 1, 단가 > 0, 총액 = 단가 × 수량 |

상품은 논리 삭제하며 옵션 삭제 API는 제공하지 않아 주문 참조를 유지합니다. FK는 모두 필수입니다. 스키마 생성의 기준은 DDL입니다(`ddl-auto=none`). 일부 엔티티 길이 메타데이터는 DDL과 차이가 있습니다(비밀번호 해시: DDL 100 / 엔티티 255). 자동 동기화를 적용한 상태는 아닙니다.

---

## 07. Technical Challenges

### 7.1 동시 주문 — 옵션 단위 비관적 락

**문제**: 재고 조회와 차감이 분리되면 여러 요청이 같은 재고를 읽고 초과 판매할 수 있습니다. 운영 장애 사례가 아니라 한정 수량 상품을 위해 예방한 경쟁 조건입니다.

- **선택**: `PESSIMISTIC_WRITE`로 주문할 **옵션 행**을 잠급니다. 같은 사이즈 요청을 직렬화하고 다른 옵션까지 한 잠금으로 묶지 않습니다.
- **이유**: 재고 확인·차감 순서를 DB가 보장하도록 했습니다. 낙관적 락 실패 재시도나 분산 락 인프라를 추가하지 않는 단일 DB 구성의 선택입니다. 비교 성능은 측정하지 않았습니다.
- **범위**: 락 → 멱등키 재확인 → 판매 상태·재고 검사 → 재고 차감·주문 저장 → 커밋까지 하나의 트랜잭션입니다. 관리자 재고 변경도 같은 옵션 락을 사용합니다.
- **결과**: 2026.11.29 MySQL 기록에서 **재고 10개·서로 다른 키 100건 → 성공 10, 재고 부족 90, 예상 밖 예외 0, 최종 재고 0, 주문 10건**을 확인했습니다. 이번 재실행 결과는 아닙니다.

코드: [옵션 락](backend/src/main/java/com/kix/domain/product/repository/ProductOptionRepository.java) · [주문 서비스](backend/src/main/java/com/kix/domain/order/service/OrderService.java) · [동시 주문 테스트](backend/src/test/java/com/kix/domain/order/service/OrderConcurrencyTest.java).

### 7.2 중복 주문 — 멱등키와 UNIQUE 제약

**문제**: 응답 유실 후 같은 구매를 재시도해도 주문·재고 차감은 한 번이어야 합니다. 키만 같고 옵션·수량이 다르면 기존 주문을 성공으로 돌려주면 안 됩니다.

1. 프론트는 구매 시도별 `Idempotency-Key`를 만들고 같은 시도의 재시도에 재사용합니다. 서버는 16–64자의 영문·숫자·`_`·`-` 형식을 검증합니다.
2. Facade가 `(회원, 키)`를 먼저 조회합니다. 같은 내용이면 기존 주문, 다른 옵션·수량이면 **409 `IDEMPOTENCY_KEY_CONFLICT`**입니다.
3. 신규 요청은 옵션 락을 획득한 **뒤에 키를 다시 확인**합니다. 앞선 요청이 마지막 재고를 샀더라도 재전송은 재고 부족 대신 기존 주문으로 응답합니다.
4. 서로 다른 옵션은 락도 다르므로 같은 키의 동시 삽입을 **DB UNIQUE**가 최종 차단합니다.
5. 충돌 트랜잭션은 재고 차감까지 롤백합니다. 트랜잭션이 없는 `OrderFacade`가 예외를 받고 **별도 읽기 트랜잭션**으로 기존 주문을 조회합니다. 관련 주문이 없으면 원래 무결성 예외를 다시 던집니다.

```mermaid
sequenceDiagram
    participant C as Client
    participant F as OrderFacade (트랜잭션 없음)
    participant S as OrderService
    participant D as MySQL
    C->>F: 옵션·수량 + Idempotency-Key
    F->>S: 기존 키 조회 (읽기 트랜잭션)
    S->>D: 회원 + 키 조회
    D-->>S: 없음
    S-->>F: 신규 요청
    F->>S: placeOrder (READ COMMITTED)
    S->>D: 옵션 SELECT FOR UPDATE → 키 재확인
    alt 기존 주문 발견
        S-->>F: 내용 비교 후 기존 주문 / 충돌
    else 신규 주문
        S->>D: 재고 차감 + 주문 INSERT + COMMIT
        alt UNIQUE 충돌
            D-->>S: ROLLBACK (재고 포함)
            S-->>F: DataIntegrityViolationException
            F->>S: 별도 트랜잭션 재조회·내용 비교
            S-->>F: 기존 주문 / 충돌
        else 커밋 성공
            S-->>F: 새 주문
        end
    end
    F-->>C: 최초 201 / 재전송 200 / 다른 내용 409
```

**과거 MySQL 검증**: 재고 1개에 같은 키·내용 10건은 생성 결과 1건·재전송 결과 9건, 재고 부족 0건입니다(HTTP 상태 매핑은 Controller 테스트로 확인). 같은 키·다른 옵션 동시 요청은 주문 1건과 충돌, 실패 옵션 재고 복원을 확인했고 5회 반복 모두 통과했습니다.

코드: [OrderFacade](backend/src/main/java/com/kix/domain/order/service/OrderFacade.java) · [Facade 동시성 테스트](backend/src/test/java/com/kix/domain/order/service/OrderFacadeConcurrencyTest.java) · [DEC-032](docs/decisions.md#dec-032-주문-처리-순서재전송-응답타인-주문-정책-확정).

### 7.3 트랜잭션 — 주문 저장과 재고 차감의 원자성

- **Problem**: 재고만 줄고 주문 저장이 실패하면 재고가 유실됩니다. 락 이후 과거 스냅샷으로 키를 조회하면 앞선 커밋을 놓칠 수 있습니다.
- **Cause**: 원자성 경계·키 재조회 시점이 맞아야 합니다. UNIQUE 위반 후 같은 트랜잭션에서 복구 조회를 이어가는 방식도 피해야 합니다.
- **Solution**: 차감·생성을 하나의 `READ_COMMITTED` 트랜잭션으로 처리합니다. 잠금 대기 후 키 조회가 앞선 커밋을 읽도록 선택했고 충돌 복구는 Facade에서 분리했습니다. 금액은 서버가 계산해 구매 시점 값을 저장합니다.
- **Result**: [롤백 테스트](backend/src/test/java/com/kix/domain/order/service/OrderTransactionTest.java)는 서비스에 65자 키를 직접 전달해 DB 오류를 유도하고 **재고 5개 유지·주문 없음**을 단언합니다. 외부 API는 키 길이를 먼저 거부하며, 이 테스트는 내부 원자성 검증입니다. 과거 실행 기록과 이후 Backend CI 성공을 확인했습니다.

업무 오류는 `ProblemDetail`과 코드로 구분합니다(재고 부족·키 충돌 409, 타인/없는 주문 404). 잠금 실패의 503 `ORDER_LOCK_TIMEOUT` 매핑은 구현했으나 실제 타임아웃 재현은 미검증입니다.

### 7.4 개발·검토 중 발견한 문제

| 사례 | Problem / Cause | Solution | Result |
| --- | --- | --- | --- |
| 테스트 데이터 충돌 | 자동 테스트·수동 가입이 같은 DB를 사용해 이메일 UNIQUE 위반 | 테스트 `kix_test`, CI `kix_ci` 분리 | 과거 주문 회귀 67개 통과. 개발 DB 전후 건수 동일 기록 |
| 브랜드 시드 충돌 | 대소문자 무시 비교로 테스트 `NEW BALANCE`와 시드 `New Balance` 충돌 | 테스트 이름을 `TEST-NEW-BALANCE`로 변경 | 정책 브랜치 회귀 69개 통과 기록 |
| 유니코드 공백 | 요청 검증·도메인의 판단이 달라 빈 리뷰·상품명이 통과하거나 500 | 공통 `VisibleText`로 검증 통일 | PR #28: 수정 전 등록 201·수정 500 → 수정 후 400. 회귀 테스트 포함 |
| 댓글 초기화 누락 위험 | V2 파일만 추가하면 CI·새 배포 DB에 자동 적용되지 않음 | CI·Compose 초기화에 V2 명시 | PR #31 검토 반영, V2 적용 Backend CI 성공. 기존 DB는 수동 적용 필요 |

재고·중복 주문 경쟁은 예방 설계이고, 데이터 충돌·공백 검증은 실제 개발 중 발견한 문제입니다. 마지막 항목은 PR 검토에서 막은 누락 위험이며 운영 장애 사례는 아닙니다.

---

## 08. Test & Verification

**이번 실행, 과거 실행 기록, CI 결과를 구분합니다.** 측정하지 않은 커버리지·TPS·응답 시간 개선율은 기재하지 않습니다.

| 검증 | 환경·시점 | 확인 결과 |
| --- | --- | --- |
| 프론트 테스트 | 이번 · Node 24.21.0 · main 기준 | **31 성공 / 0 실패 / 0 skip**. 샘플 로직·계약·SSR smoke 포함 |
| 프론트 lint·build | 이번 · lockfile 설치 후 | 모두 성공. React Router `use client` 번들 경고 1건 |
| Backend CI | 11.30 · Java 21 / MySQL 8.4 / Ubuntu 24.04 | [main `324ed4e` 전체 테스트 성공](https://github.com/budurang22/kix-project/actions/runs/46361992005). 현재 main과 backend 동일. 로그에 총 개수 미출력 |
| Frontend CI | 11.30 · main `57ebf06` | [lint·test·build 성공](https://github.com/budurang22/kix-project/actions/runs/46362354583) |
| Images CI | 11.30 · PR #34 head `9f6b240` | [이미지 2개 빌드 성공](https://github.com/budurang22/kix-project/actions/runs/46362302153). 컨테이너 실행·배포 테스트 아님 |
| 주문 회귀 | 과거 11.29 · Java 21 / MySQL 8.4 / `kix_test` | **67 성공 / 0 실패 / 0 오류 / 0 skip**. 당시 주문 브랜치 수치 |
| 계약 기반 브라우저 | 과거 PR #32 · Playwright/Chromium | 주문·리뷰/댓글·관리자 스크립트 3종 통과. 가상 API 응답 기반 |
| 실제 배포 API 연동 | 과거 PR #32 · 로컬 화면 → 운영 API | 가입·로그인·주문·동일 키·좋아요·리뷰/댓글·마이페이지 통과. 관리자 쓰기 미실행 |
| 운영 읽기 | 이번 · HTTPS GET/HEAD | 메인 200, 상품 11개·브랜드 3개, 상품 12 상세 옵션 8개, 관리자 무인증 401 |

<details>
<summary>핵심 시나리오와 테스트 코드</summary>

아래 주문 결과는 `docs/progress.md`와 당시 협업 기록에 남은 **2026.11.29 실제 MySQL 실행 결과**입니다. 이번 재실행 결과로 제시하지 않습니다.

| 시나리오 | 실제 확인 결과 | 테스트 |
| --- | --- | --- |
| 재고 10개·서로 다른 키 100건 | 성공 10 / 재고 부족 90 / 최종 재고 0 / 주문 10건 | [OrderConcurrencyTest](backend/src/test/java/com/kix/domain/order/service/OrderConcurrencyTest.java) |
| 재고 1개·동일 키 10건 | 새 주문 1 / 재전송 9 / 재고 부족 0 / 주문 1건 | [OrderFacadeConcurrencyTest](backend/src/test/java/com/kix/domain/order/service/OrderFacadeConcurrencyTest.java) |
| 동일 키·다른 수량/옵션 | 409, 다른 옵션 경쟁 시 실패 옵션 재고 유지 | [OrderControllerTest](backend/src/test/java/com/kix/domain/order/controller/OrderControllerTest.java) · Facade 동시성 테스트 |
| 주문 저장 DB 오류 | 재고 5개 유지 / 해당 주문 없음 | [OrderTransactionTest](backend/src/test/java/com/kix/domain/order/service/OrderTransactionTest.java) |
| 다른 회원 주문 상세 | 존재 여부를 숨기는 404 | OrderControllerTest |

도메인 단위, Mockito Facade 단위, 실제 MySQL JPA·서비스 통합, MockMvc 인증·인가 테스트가 있습니다. H2로 동시성 검증을 대체하지 않습니다. 스레드 100개 시나리오는 성능 벤치마크가 아니며 DB 커넥션 풀·실행 환경의 영향을 받습니다.

</details>

이번 환경은 Docker daemon 미실행과 Gradle 소켓·Chromium 시작 제한으로 **백엔드·브라우저 테스트·신규 캡처를 재실행하지 못했습니다**. 운영 쓰기 검증도 실행하지 않았습니다. [검증 근거·한계](docs/assets/readme/verification.md)를 함께 확인하세요.

---

## 09. CI/CD & Deployment

**자동화 범위는 CI까지이며 운영 반영은 수동입니다.** 워크플로에는 레지스트리 push, SSH/SSM 접속, 배포 트리거가 없습니다.

```mermaid
flowchart TB
    P["PR · 경로 필터 적용"] --> B["Backend CI · Java 21 + MySQL 8.4 테스트"]
    P --> F["Frontend CI · npm ci → lint → test → build"]
    P --> I["Images CI · Docker 이미지 2개 빌드"]
    M["main/develop push · 경로 필터 적용"] --> B
    M --> F
    I --> X["CI 종료 · 이미지 등록·배포 없음"]
    O["개발자 · 운영 수동 반영"] -.-> G["서버 소스 갱신·Compose build/up 구성"]
    G -.-> N["Nginx + Backend + MySQL"]
    N -.-> L["서비스: https://kix.n-e.kr"]
```

- Backend CI: MySQL 8.4 → V1·V2 SQL 순서 적용 → `./gradlew test --no-daemon`. 실패 시 리포트 업로드.
- Frontend CI: Node 24 → `npm ci` → lint·test·API 모드 build.
- Images CI: PR에서 멀티 스테이지 이미지 빌드만 확인합니다. **이미지 저장소는 구성되어 있지 않습니다.**
- 서버용 Compose: 소스에서 이미지 빌드, MySQL healthcheck 후 백엔드 시작, Nginx 정적 파일·API 프록시, named volume 사용.
- HTTPS 외부 접속은 확인했지만 인증서 발급·갱신, 종료 위치, EC2 업데이트 명령·실행 로그는 미확인입니다. 점선의 수동 구간은 구성 기준입니다.
- V1·V2·시드는 **빈 볼륨 첫 실행에만** 적용됩니다. Flyway는 없으며 기존 DB의 V2는 별도 적용해야 합니다.

[Live Demo — https://kix.n-e.kr](https://kix.n-e.kr) · [워크플로](.github/workflows) · [PR #29 배포 구성](https://github.com/budurang22/kix-project/pull/29) · [PR #34 main 반영](https://github.com/budurang22/kix-project/pull/34)

---

## 10. Project Structure

```text
kix-project/
├── backend/              # 도메인별 Spring API, JPA, SQL, JUnit 테스트
├── frontend/             # React 화면·API·Node/Playwright 테스트
├── infra/                # Compose, Dockerfile, Nginx, MySQL 초기화
├── docs/                 # 기획·설계·API·결정·진행 기록
│   └── assets/readme/    # 브랜드 배너·화면·검증 근거
├── design/               # 승인 기록, 토큰, 기획 시안
├── .github/workflows/    # Backend / Frontend / Images CI
└── .claude/              # 모드·영역별 규칙, 도구 가드, 작업 절차
```

---

## 11. Getting Started

**전체 Compose 실행은 런타임을 이미지 안에서 빌드합니다.** 필수: Git, Docker Engine/Desktop + Compose v2. 개별 개발은 JDK 21, Node.js 24/npm이 추가로 필요합니다.

```bash
git clone https://github.com/budurang22/kix-project.git
cd kix-project
cp .env.example .env
```

`.env`를 로컬 전용 값으로 채웁니다. `JWT_SECRET`은 `openssl rand -hex 32` 등으로 생성하고 커밋하지 않습니다.

```dotenv
MYSQL_ROOT_PASSWORD=replace-with-local-root-password
MYSQL_DATABASE=kix
MYSQL_USER=kixapp
MYSQL_PASSWORD=replace-with-local-app-password
JWT_SECRET=replace-with-at-least-32-random-bytes
FRONTEND_PORT=8088
```

### 전체 Docker Compose 실행

```bash
docker compose -p kix-demo -f infra/docker-compose.prod.yml --env-file .env up -d --build
docker compose -p kix-demo -f infra/docker-compose.prod.yml --env-file .env ps
# http://localhost:8088 (FRONTEND_PORT=8088 기준)
```

새 볼륨에서 V1 → V2 → 데모 시드가 적용됩니다. `kix-mysql` 개발 스택과 별도 프로젝트·볼륨을 사용합니다. 종료 시 볼륨은 보존합니다.

```bash
docker compose -p kix-demo -f infra/docker-compose.prod.yml --env-file .env down
```

가입은 USER만 만들며 관리자 역할은 로컬 DB에서 별도 부여하는 정책입니다. `.env.example`의 `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `JWT_EXPIRATION_MINUTES`는 현재 코드가 읽지 않습니다.

<details>
<summary>개별 실행 — MySQL / Spring Boot / Vite</summary>

루트에서 로컬 MySQL을 실행합니다. 이 구성은 **MySQL만 실행하며 스키마를 자동 생성하지 않습니다.** 3306 포트가 비어 있어야 합니다.

```bash
docker compose -f infra/docker-compose.yml --env-file .env up -d
docker compose -f infra/docker-compose.yml --env-file .env ps
```

DB가 준비되면 **새 로컬 DB**에 V1·V2를 순서대로 적용합니다. 비밀값을 출력하지 않고 컨테이너 환경변수를 사용합니다.

```bash
docker exec -i kix-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' \
  < backend/src/main/resources/db/migration/V1__init.sql
docker exec -i kix-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' \
  < backend/src/main/resources/db/migration/V2__review_comments.sql
# 시드는 START TRANSACTION만 있으므로 같은 연결에서 COMMIT을 덧붙입니다.
{ cat backend/src/main/resources/db/seed/dev-seed.sql; echo 'COMMIT;'; } | \
  docker exec -i kix-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'
```

백엔드는 `.env`를 자동으로 읽지 않으므로 export가 필요합니다.

```bash
# 저장소 루트 · JDK 21 사용
set -a
source .env
set +a
cd backend
./gradlew bootRun
# http://localhost:8080
```

다른 터미널에서 프론트를 실행합니다. `/api` 개발 프록시는 기본 `http://localhost:8080`입니다.

```bash
cd frontend
npm ci
VITE_PRODUCT_DATA_SOURCE=api npm run dev
# Vite가 출력한 로컬 URL (기본 5173)
```

별도 API 주소는 `API_PROXY_TARGET`으로 지정합니다. `VITE_*`는 빌드 시 번들에 포함되는 공개 설정이므로 비밀값을 넣지 않습니다.

</details>

<details>
<summary>테스트 실행 — 운영 DB와 분리</summary>

백엔드는 실제 MySQL이 필요합니다. 위와 같은 V1·V2를 적용한 **빈 테스트 전용 DB**와 계정을 준비하고 개발 DB·시드를 연결하지 않습니다. 테스트는 데이터를 생성·정리합니다.

```bash
# backend/ · 준비한 테스트 DB/계정으로 지정
export MYSQL_DATABASE=kix_test
export MYSQL_USER=kix_test_user
export MYSQL_PASSWORD='<local-test-password>'
export JWT_SECRET='<at-least-32-random-bytes>'
./gradlew cleanTest test
# 보고서: backend/build/reports/tests/test/index.html
```

새 DB·계정 준비까지 포함한 실행 기준은 [Backend CI](.github/workflows/backend-ci.yml)에 있습니다. 기본 DB가 `kix`이므로 `MYSQL_DATABASE`를 반드시 명시합니다.

```bash
cd frontend
npm ci
npm test
npm run lint
npm run build
```

계약 기반 브라우저 검사는 API 모드 Vite를 띄운 뒤 실행합니다. 테스트 내부에서 응답을 대체하며 운영 DB를 쓰지 않습니다.

```bash
# frontend/ · 최초 한 번
python3 -m venv /tmp/kix-playwright
/tmp/kix-playwright/bin/pip install playwright
/tmp/kix-playwright/bin/playwright install chromium

# 터미널 1
VITE_PRODUCT_DATA_SOURCE=api npm run dev -- --host 127.0.0.1 --port 5188 --strictPort

# 터미널 2 · frontend/
KIX_TEST_BASE_URL=http://127.0.0.1:5188 /tmp/kix-playwright/bin/python tests/browser-order-api.py
KIX_TEST_BASE_URL=http://127.0.0.1:5188 /tmp/kix-playwright/bin/python tests/browser-engagement-api.py
KIX_TEST_BASE_URL=http://127.0.0.1:5188 /tmp/kix-playwright/bin/python tests/browser-admin-api.py
```

`browser-live-commerce.py`는 새 회원·주문을 남기므로 일반 실행 절차에 포함하지 않습니다. 과거 승인된 실행은 [PR #32](https://github.com/budurang22/kix-project/pull/32)에 있습니다.

</details>

---

## 12. AI Collaboration & Development Process

**설계·초기 직접 구현과 AI 구현 범위를 구분했습니다.** 구현 완료가 소유자의 학습 완료를 의미하지는 않습니다.

| 주체 | 실제 역할·기록 |
| --- | --- |
| 프로젝트 소유자 | 판매 경험 기반 기획, DB·인증·주문 정책 결정, 초기 스키마·회원·인증·상품 조회·주문 도메인 직접 구현, TDD 실행, PR 검토·병합·배포 |
| Claude Code | 초기 멘토링·리뷰. 11.29 구현 모드 승인 후 주문 웹 계층·Facade·추가 테스트, 상품 정책·좋아요·리뷰·댓글·관리자 및 인프라 구성 지원 |
| Codex | 별도 프론트 worktree에서 React UI·API 연결, 계약 기반 테스트·브라우저 검증, README 리뉴얼 |
| ChatGPT | 서비스 기획·기술 설계 교차 검토, 브랜드·UI/UX·디자인 설계 지원 |

- **Learning Mode**: 설명·실패 테스트 → 소유자 직접 구현 → 리뷰. 옵션 재고 차감의 RED 5개 실패 → GREEN 5개 통과가 [TDD 기록](docs/learning/tdd.md)에 남아 있습니다. 전체 기능을 TDD로 개발했다고 표현하지 않습니다.
- **Implementation Mode**: 11.29 [DEC-033](docs/decisions.md)에 따라 Claude의 백엔드 직접 구현·테스트 범위를 확대했습니다. 소유자가 작성한 주문 도메인 위에 웹 계층·복구 흐름을 추가했습니다.
- **API Contract First**: 저장소 명세와 로컬 공유 `kix-collaboration/API-CONTRACT.md`의 변경 이력을 대조해 기능별로 연결했습니다. 공유 계약·상태·요청 파일은 로컬 인수인계 자료로 저장소에는 포함되지 않습니다.
- **작업 분리**: `feature/*`·Git Worktree로 영역을 나누고 `*-STATUS.md`·`*-REQUESTS.md`로 준비 상태·요청을 전달했습니다.
- **검토**: 단위·통합 → 계약 기반 브라우저 → 승인된 실제 API 검증 → PR 검토·소유자 병합. PR #31의 V2 초기화 보완, #32·#34의 통합 이력이 근거입니다.

근거: [CLAUDE.md](CLAUDE.md) · [개발 기록](docs/progress.md) · [기술 결정](docs/decisions.md) · [PR #32](https://github.com/budurang22/kix-project/pull/32). 로컬 자료의 확인 범위는 [검증 기록](docs/assets/readme/verification.md)에 남겼습니다.

---

## 13. Project Documentation

실제로 존재하는 저장소 문서만 연결했습니다. 초기 문서에는 계획·과거 상태가 남아 있으므로 현재 구현은 코드와 README 검증 기준을 우선합니다. 공개 권한 미확인 Notion 링크는 제외했습니다.

| 문서 | 내용·기준 |
| --- | --- |
| [기획서](docs/01-project-plan.md) · [기능 명세](docs/02-feature-spec.md) | 기획 배경·기간·초기 요구사항 |
| [화면 설계](docs/03-wireframe.md) · [디자인 승인](design/approved.md) · [디자인 자료](design/README.md) | 화면 계획·승인 컨셉·토큰 |
| [ERD](docs/05-erd.md) · [설계 보강](docs/design-revision-v1.2.md) | 설계 이력. 실제 제약은 V1·V2 DDL 우선 |
| [API 명세](docs/06-api-spec.md) | 인증·상품·주문 기본 계약 |
| [좋아요](docs/api-likes.md) · [리뷰](docs/api-reviews.md) · [댓글](docs/api-comments.md) · [관리자](docs/api-admin.md) | 기능별 API·정책 |
| [기술 스택·아키텍처](docs/tech-stack.md) · [플로우차트](docs/08-flowchart.md) | 검토안·목표 포함. 현 배포는 README·infra 우선 |
| [테스트·트러블슈팅 계획](docs/09-test-troubleshooting.md) | 초기 목표 문서. 성공 결과로 인용하지 않음 |
| [실행·진행 기록](docs/progress.md) · [학습/TDD](docs/learning/tdd.md) | 실제 구현·테스트·직접 작성 범위, 당시 날짜 확인 |
| [기술적 의사결정](docs/decisions.md) | 주문 처리·보안·기술 선정·모드 전환 |
| [README 검증 근거](docs/assets/readme/verification.md) | 코드·CI·운영 확인, 이미지 출처, 재현 한계 |
