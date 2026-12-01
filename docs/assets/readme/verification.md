# README 검증 근거

검증일: 2026-12-01 KST. README와 문서 에셋만 변경했다. 이 기록은 현재 구현과 초기 설계 문서를 구분하기 위한 근거이며, 전체 운영 환경 감사나 새 E2E 결과가 아니다.

## 1. 분석 기준과 출처

| 대상 | 확인 내용 |
| --- | --- |
| 원격 갱신 | `git fetch origin` 성공. main `57ebf06411ecd4d4e5fc27ea6a73410d2b14e2b1`, develop `9f6b2409a086f44a5b96dc12ac8d9444addd3318` |
| 브랜치 비교 | main은 PR #34로 develop의 프론트 API 통합을 포함. 두 브랜치의 추적 파일 내용 차이 없음 |
| 작업 분리 | 최신 origin/main에서 `docs/readme-renewal`을 새 worktree로 생성. 기존 develop의 `.claude` 수정·미추적 디자인 자료·다른 worktree를 보존 |
| Backend | Gradle, 엔티티·DDL, 주문 Service/Facade/Repository/Controller·예외 처리, 인증·관리자·좋아요·리뷰·댓글 소스·테스트 |
| Frontend | package.json/lockfile, 라우트·API 어댑터·모드 설정, Node 테스트, 브라우저 검사 스크립트 |
| Infra | Dockerfile 2개, 개발/서버 Compose, Nginx, MySQL 초기화, Actions 워크플로 3개 |
| 문서 | docs 기획·명세·화면·ERD·API·스택·흐름·테스트 계획·결정·진행·세션·TDD, 디자인 토큰·로고·승인 기록 |
| 협업 | CLAUDE.md·규칙·Git 이력, 저장소 밖 `kix-collaboration`의 계약·상태·요청·통합 문서, PR #28–#34 |

로컬 공유 문서는 오래된 항목과 최신 항목이 함께 있으므로 현재 코드를 우선했다. 공유 폴더 자체는 커밋하지 않는다. AI 도구의 비공개 원본 대화 전체를 확인한 것은 아니다.

주요 공개 근거:

- [PR #28](https://github.com/budurang22/kix-project/pull/28): 관리자 재고 락, 공백 검증의 수정 전후, 과거 MySQL 테스트 환경.
- [PR #29](https://github.com/budurang22/kix-project/pull/29): 이미지 빌드·Compose·Nginx·CI 구성. 작성 당시 서버 실행은 미검증이었다는 범위 포함.
- [PR #31](https://github.com/budurang22/kix-project/pull/31): 댓글 V2 초기화 연결 수정 커밋 `32dc69f`.
- [PR #32](https://github.com/budurang22/kix-project/pull/32): 계약 기반 브라우저와 실제 배포 API 검증 구분, 관리자 운영 쓰기 미검증.
- [PR #33](https://github.com/budurang22/kix-project/pull/33)·[PR #34](https://github.com/budurang22/kix-project/pull/34): main 통합 순서와 수동 배포 범위.
- [진행 기록](../../progress.md)·[결정 기록](../../decisions.md)·[TDD](../../learning/tdd.md): 소유자 직접 작성 범위, 초기 주문 도메인과 AI 추가 구현, 당시 테스트 결과.

## 2. 테스트·배포 확인

### 이번 직접 실행

| 명령·요청 | 결과 |
| --- | --- |
| `npm ci` | lockfile 기준 설치 성공. 프로젝트 의존성 파일 변경 없음 |
| `npm test` | Node 24.21.0, 테스트 31, 성공 31, 실패 0, 취소 0, skip 0, todo 0 |
| `npm run lint` | 성공 |
| `npm run build` | 성공. Vite 8.4.0, React Router `use client` 지시어 경고 1건 |
| `HEAD https://kix.n-e.kr` | HTTP/2 200, `server: nginx/1.28.3` |
| `GET /` | 200, KIX 제목·SPA 진입 HTML·JS/CSS 링크 확인 |
| `GET /api/products` | 성공, `totalElements=11`. 품절 상품 포함, 판매 중지 상품 미노출 |
| `GET /api/brands` | 성공, 브랜드 3개 |
| `GET /api/products/12` | 성공, Jordan 1 High·옵션 8개. `sizeMm` 계약 확인 |
| `GET /api/admin/products` (무인증) | 401 |
| 공개 JS 번들 읽기 | `/assets/index-CW_eo5pP.js`에서 주문·댓글·리뷰 경로, `Idempotency-Key`, `stockDelta` 확인. main SHA와 실행 환경을 증명하는 방식은 아님 |

모든 운영 요청은 GET/HEAD였다. 인증 토큰·개인 비밀번호·운영 계정을 사용하거나 새로 만들지 않았다. 운영 주문·좋아요·리뷰·댓글·재고를 변경하지 않았다.

### GitHub에서 확인한 과거 CI

| CI | 커밋·범위 | 결과 |
| --- | --- | --- |
| [Backend CI](https://github.com/budurang22/kix-project/actions/runs/46361992005) | main `324ed4e`, Java 21·MySQL 8.4·Ubuntu 24.04. 현재 main과 backend 파일 동일 | completed / success. MySQL·V1/V2·전체 테스트 단계 성공 |
| [Frontend CI](https://github.com/budurang22/kix-project/actions/runs/46362354583) | main `57ebf06` | completed / success |
| [Images CI](https://github.com/budurang22/kix-project/actions/runs/46362302153) | PR #34 head `9f6b240` | completed / success. 빌드만 검증 |

추가로 PR #33 head `98b9f5e`의 Backend CI `46361968405`, job `141658927968` 로그에서 `BUILD SUCCESSFUL in 49s`를 확인했다. 전체 테스트 수가 로그에 나오지 않아 최신 백엔드 총 개수는 추정하지 않았다. CI 테스트 성공과 컨테이너 운영 기동·HTTPS 구성 성공은 다른 검증이다.

### 과거 실행 기록의 재확인

- `docs/progress.md`와 로컬 `BACKEND-STATUS.md`: 2026-11-29 Java 21·MySQL 8.4·`kix_test`, 주문 브랜치 회귀 67 성공 / 0 실패 / 0 오류 / 0 skip. 현재 전체 테스트 수로 표시하지 않았다.
- 같은 기록과 테스트 소스: 100건/재고 10 → 성공 10·재고 부족 90·최종 재고 0·주문 10건. 재고 1·동일 키 10 → 생성 결과 1·재전송 9·재고 부족 0. Facade 결과의 created 플래그와 실제 HTTP 201/200 매핑을 구분했다.
- 동일 키·다른 옵션 경쟁: 5회 반복 통과, UNIQUE 충돌·롤백 후 별도 재조회 경로 확인 기록. 실패 옵션의 재고 유지.
- 롤백 테스트는 요청 DTO를 통과시키는 API 시험이 아니라 내부 Service에 65자 키를 직접 전달하는 DB 오류 시험이다. 재고 5 유지·주문 없음 단언 확인.
- `OrderControllerTest`: 타인 주문 404, 키·권한·재고·재전송 응답. 당시 HTTP 25/25 기록은 전체 HTTP 검증 수가 아닌 주문 시나리오 수다.
- PR #32와 남아 있는 `kix-api-deployed-verification/report.json`: `mode=deployed-api`, `complete=true`, 로컬 화면→운영 API 검증, 브라우저 오류 0. 새 테스트를 실행한 것은 아니다. 관리자 운영 CRUD는 검증되지 않았다.
- 계약 기반 `browser-order-api.py`, `browser-engagement-api.py`, `browser-admin-api.py`는 가상 응답 검사다. 실제 서버 E2E로 표기하지 않았다.

### 이번 재실행 제한

- `docker ps`: Docker daemon socket이 없어 연결 실패. 기존 DB나 Docker Desktop을 시작·변경하지 않았다.
- JDK 21로 Gradle 단위 테스트 선택 실행 시도: `FileLockContentionHandler` 생성 중 `java.net.SocketException: Operation not permitted`. 테스트 시작 전 환경 오류이며 테스트 단언 실패가 아니다.
- Python Playwright/Chromium 캡처 시도: macOS `bootstrap_check_in ... Permission denied (1100)`, `TargetClosedError`. 브라우저 시작 전 실패했다. 운영 쓰기 차단 코드가 있는 읽기 전용 스크립트를 사용했으나 브라우저 검증 결과는 생성되지 않았다.
- 운영 신규 캡처, 로그인·주문·마이페이지·관리자 새 캡처, Light/Dark/모바일 GitHub 화면의 실제 렌더링은 확인하지 못했다.
- AWS 계정·SSH·컨테이너 조회, 보안그룹·EC2 사양·인증서·TLS 종료 주체, 실행 중 코드의 정확한 커밋은 미확인이다. 저장소 설정과 외부 HTTP 상태까지만 기록했다.
- 처리량, 테스트 커버리지 비율, 성능 개선율, 장애 복구·볼륨 복구는 측정하지 않았다.

## 3. 이미지 출처

새 운영 캡처 성공으로 표시하지 않는다. 기존 자료의 출처를 남기고 캡처 자체의 UI를 수정하지 않은 채 WebP 품질 82로 압축했다. 이미지 속 상품은 AI 생성 데모 에셋이다.

| 파일 | 원본·확인 범위 |
| --- | --- |
| `banner.svg` | 기존 `frontend/public/images/brand/logo-white.svg`의 path·라임 점을 그대로 사용한 README 전용 벡터. 검정 배경·흰 글자·라임 강조, 외부 폰트·CSS·JS 없음 |
| `home.webp` | 로컬 Downloads의 `kix.n-e.kr_.png`(1333×1774) 재사용. 파일명에 운영 URL이 있지만 촬영 도구·접속 환경·촬영 시점은 독립 확인하지 못했다. 이번 공개 GET의 상품명·가격·브랜드와 내용 일치. 새 운영 캡처라고 단정하지 않음 |
| `products.webp` | 과거 `/private/tmp/kix-pr27-live-approved/products-1440.png`(1440×2090). 11.29 로컬 Vite 5187·실API 디자인 검증, 보고서 `mode=live-read`, `complete=true` 확인 |
| `mobile.webp` | 같은 검증의 `home-390.png`(390×2209). 당시 보고서에 1440/768/390/320px 가로 넘침 없음·이미지 오류 없음·브라우저 오류 없음 기록 |

위 3개 화면은 육안으로 검토했으며 회원 이메일·개인정보·토큰·관리자 자격 증명은 보이지 않는다. 과거 상세 캡처에는 주문 준비 중 문구와 이전 포커스 테두리가 있어 현재 구현을 오해할 수 있으므로 제외했다. 회원·주문·관리자 Mock 화면도 새 운영 검증으로 혼동하지 않도록 추가하지 않았다.

아키텍처·ERD·주문 시퀀스·CI 흐름은 README의 Mermaid 원문으로 관리한다. 동일 내용의 `architecture.svg`, `erd.svg`를 중복 생성하지 않았다.

## 4. 문서 검증 기준

- 이미지 경로는 저장소 상대 경로, 배너는 배경·글자색 고정, 본문은 GitHub 기본 스타일 사용. 외부 CSS/JavaScript 의존성 없음.
- Markdown 파서·GitHub heading slug 기준 상대 파일·섹션·이미지 참조 48종을 검사해 누락 0건을 확인했다. HTML div/details/summary의 여닫힘과 이미지 대체 텍스트도 확인했다.
- Mermaid flowchart 2개·ERD·sequenceDiagram 총 4개가 파서 검사를 통과했다. GitHub 호스팅 환경에서의 실제 렌더링 검증과는 구분한다.
- SVG XML 파싱·래스터 미리보기 생성·배너 육안 검토를 마쳤다. Shields.io 배지 6개는 모두 HTTP 200이다. 화면 WebP 3개와 배너·검증 문서 합계는 약 240KiB다.
- Getting Started 명령은 Compose·Dockerfile·properties·시드의 COMMIT 방식·Vite proxy·브라우저 스크립트를 대조했다. 이번 환경에서 전체 기동을 재현하지는 못했다.
- `.env` 실제 파일은 읽거나 포함하지 않았다. 모든 변수 예시는 치환용 문자열이다.
- 범위는 README와 `docs/assets/readme/`뿐이며 앱·DB·인프라·워크플로 설정은 변경하지 않았다.
