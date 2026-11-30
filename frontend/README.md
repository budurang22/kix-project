# KIX 프론트엔드

현재 상품 옵션 응답의 사이즈 필드는 `sizeMm`입니다(백엔드 `9de3860` 반영). 아래 이전 Phase 기록의 `sizeMn`은 당시 계약을 기록한 이력입니다.

## 1. 실행

frontend 폴더에서 `npm ci`, `npm run dev`를 실행합니다. Node 24.21.0 / npm 11.19.0에서 검증했습니다.

기본 API 주소는 `/api`, 개발 프록시 대상은 `http://localhost:8080`입니다. `.env.example`은 공개 설정만 포함합니다. 운영에는 기존 Nginx `/api` 프록시와 SPA fallback이 필요합니다. 운영 설정은 변경하지 않았습니다.

## 2. Phase 1·2 보고 (2026-11-28)

1. **완료 기능**: React/Vite/Tailwind, ESLint/Prettier, 기본 라우팅, Header/Footer·검색, 버튼·입력·모달·페이지네이션·로딩/오류/빈 상태, Axios, 메모리 인증·만료·로그아웃, 회원/관리자 접근 제어. API 연결을 위한 기본 로그인·회원가입 화면 포함. 최종 시안 구현은 아닙니다.
2. **생성 파일**: package.json/lockfile, Vite/ESLint/Prettier/EditorConfig 설정, .env.example, index.html, src의 api/components/features/auth/hooks/layouts/pages/routes/styles, tests, 이 문서. 기존 .gitkeep 보존. 작성 범위는 frontend 내부입니다.
3. **기술 결정**: React 19.3.1, Vite 8.4.0, Router 7.18.7, Tailwind 4.3.5, Axios 1.21.1. npm 레지스트리와 실제 설치로 버전·peer 호환성을 확인했습니다. @eslint/js는 별도 버전인 10.0.1 사용. JSX는 Vite 기본 변환 사용. React 상태 보존용 HMR 플러그인은 미도입. 토큰은 React가 구독하는 메모리에만 저장하며 이전 요청의 401이 새 세션을 지우지 않도록 토큰을 비교합니다. expiresIn은 실제 백엔드 기준 초 단위입니다.
4. **실행 명령**: 승인받은 git switch -c feature/frontend-init, npm view, npm install, npm ls --depth=0, npm run format, npm run build, npm run lint, npm test, npm run format:check, npm run dev -- --host 127.0.0.1, curl. 초기 @eslint/js 버전 오류는 레지스트리 확인 후 수정했습니다. 네트워크·포트 제한은 승인된 실행으로 검증했습니다.
5. **검증 결과**: 빌드·ESLint·포맷 검사 성공. React Router use client 지시문 빌드 경고 1건. Node 테스트 4개 통과: 세션 경쟁 상태, 오류 메시지, Axios adapter 기반 Bearer/401/403, SSR 라우팅. SSR은 공개 화면·비로그인 회원 정보 비노출·USER 관리자 거부·ADMIN 준비 화면을 확인합니다. 브라우저 리다이렉트 검증은 아닙니다. /, /login, /admin HTTP 200은 SPA HTML 제공만 확인했습니다. 설치 audit 취약점 0개. 브라우저/Playwright 환경이 없어 모바일·키보드·모달·브라우저 로그인/로그아웃은 미검증입니다.
6. **Mock 사용**: src/api/mocks/products.js는 임시 표시 모델이며 백엔드 DTO가 아닙니다. MOCK/구매 불가 표시, 이미지 준비 중 상태를 사용합니다. Mock 검색 외 브랜드 필터·상품 상세·주문·좋아요·리뷰·관리자 CRUD는 미구현입니다.
7. **백엔드 연동**: POST /api/auth/login, POST /api/auth/signup, GET /api/members/me 호출 코드를 실제 Controller/DTO에 맞췄습니다. 로그인 후 me 성공 시 세션 저장. me의 id/role만 표시. 실서버 회원가입·로그인은 실행하지 않았으며 DB도 변경하지 않았습니다. adapter 테스트와 실서버 검증은 구분합니다.
8. **확인 필요**: 상품 공개 조회와 현재 SecurityConfig 인증 필수 정책 조율, 상품 DTO·페이징, 주문 멱등성 명세, 승인 디자인 전달. Pretendard는 우선 폰트명만 지정하고 파일 미전달로 폴백합니다. 간격·브레이크포인트는 임시값입니다. 이번 사용자 지침의 직접 구현 허용을 우선했으며 공통 문서·백엔드는 변경하지 않았습니다. 기존 변경과 스테이징 삭제도 보존했습니다.
9. **다음 작업**: Phase 3 상품 검색·필터·상세/옵션 → Phase 4 주문/마이페이지 → Phase 5 관리자 → Phase 6 승인 리소스 → Phase 7 실서버·브라우저 검증. 주문 재시도 키·재고 갱신은 주문 구현 시 추가합니다. 미구현 기능을 실제 성공처럼 표시하지 않습니다.
10. **권장 커밋**: feat(frontend): 초기 환경과 공통 UI 및 인증 기반 구성. 커밋·push·PR은 미실행입니다.

## 3. 공식 참조

- [Vite](https://vite.dev/guide/)
- [Tailwind Vite 설치](https://tailwindcss.com/docs/installation/using-vite)
- [React Router 7](https://reactrouter.com/7.9.6/start/declarative/installation)
- [Axios 인터셉터](https://axios.rest/pages/advanced/interceptors)

브랜드 색상은 design/tokens/tokens.json과 사용자 지침을 CSS @theme에 반영했습니다. 보조 패키지는 ESLint용 @eslint/js·globals·Hooks 플러그인입니다. 별도 UI·상태·테스트 프레임워크는 도입하지 않았습니다.

## 4. Phase 3 — 상품 탐색·상세 (2026-11-28)

1. **완료 기능**: 홈 브랜드 탐색·샘플 미리보기, 상품 검색+브랜드 복합 필터, URL 상태 보존, 페이지네이션, 품절·판매 중지 카드, 상세 이동, 사이즈별 재고·선택, 수량 상한과 옵션 변경 시 수량 초기화, 잘못된 상품 404 안내. 로그인·회원가입 기본 화면은 Phase 2 결과를 유지합니다.
2. **변경 파일**: `src/api/products-api.js`, `src/api/mocks/products.js`, `src/features/products/`, `src/utils/product-selection.js`, `src/hooks/use-resource.js`, `src/pages/{HomePage,ProductsPage,ProductDetailPage}.jsx`, `src/routes/AppRoutes.jsx`, `tests/products.test.js`, 이 문서.
3. **결정 근거**: 상품 Controller/DTO는 아직 없습니다. 상품 데이터 접근 경계를 products-api.js로 모으고 Mock 표시 모델을 유지합니다. 실제 API 경로·DTO·페이징 계약은 확정하지 않았습니다. 필터 또는 상품 경로가 바뀌면 리소스 소유 컴포넌트를 새로 마운트해 이전 결과·선택을 초기화하고 이전 비동기 응답을 무시합니다. 비정상 page는 0, 범위를 넘은 page는 마지막 결과 페이지로 처리합니다. 새 프로젝트 의존성은 없습니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-products /private/tmp/kix-frontend-products origin/develop, npm ci, npm run format, npm run build, npm run lint, npm test. 브라우저 검증 도구는 프로젝트 밖 임시 환경에 설치했습니다.
5. **검증**: 빌드·ESLint 성공, Node 테스트 6개 통과. 검색/필터/페이징, Mock 복사 격리, 없는 상품, 품절·판매 중지·수량 상한 테스트 추가. 기존 React Router use client 지시문 빌드 경고 1건 유지. 실제 서버·DB 검증은 실행하지 않았습니다.
6. **Mock**: 샘플 상품 10개, 브랜드 2개. 가격·재고·상품명은 가상 데이터입니다. 이미지 원본은 없어 준비 중 표시를 사용합니다.
7. **API 상태**: 인증은 기존 실제 API 호출 코드를 유지하고 상품·주문 서버 요청은 보내지 않습니다. 좋아요·리뷰 미구현 안내, 구매 버튼 비활성화로 실제 주문 성공을 가장하지 않습니다. 예상 금액도 샘플이라고 명시합니다.
8. **확인 필요**: 실제 상품/브랜드/옵션 DTO, 검색·페이지 응답 계약과 공개 조회 정책. 상세 이미지·로고·폰트·최종 시안 전달 대기. 백엔드·공통 문서·원래 작업 디렉터리의 변경은 수정하지 않았습니다.
9. **다음 작업**: 주문 API 명세 준비 상태에 맞춰 주문 의도·재시도 키·오류 처리와 마이페이지를 구현합니다. 상품 API가 먼저 준비되면 Mock 변환 경계에서 실제 연동합니다.
10. **권장 커밋**: feat(frontend): 상품 탐색과 상세 옵션 화면 구현.

브라우저 검증도 완료했습니다. Chromium에서 검색·브랜드 필터·페이지 이동/초기화, 상세 링크, 품절/판매 중지 옵션 차단, 수량 상한·옵션 변경 초기화, 구매 비활성화, 상품 404, 비로그인 마이페이지 리다이렉트, 잘못된 페이지 값, 1440/800/390/320px 화면을 확인했습니다. 목록은 4/3/2열이고 목록·상세 모두 가로 넘침이 없었습니다. 브라우저 pageerror 0개. 목록/상세 PC와 상세 모바일 스크린샷을 확인했습니다. 브랜드 선택의 접근 가능한 이름을 보완했고 테스트에서 헤더 검색과 목록 검색 및 공백을 포함한 접근성 이름을 구분했습니다. 실제 인증 서버·주문 검증은 아닙니다.

재현 스크립트: `tests/browser-products.py`. 프로젝트 외부 Python Playwright + Chromium이 필요합니다. Vite를 5174 포트에서 실행한 뒤 해당 환경의 Python으로 스크립트를 실행합니다. `KIX_TEST_BASE_URL`과 `KIX_TEST_ARTIFACTS`로 주소/캡처 경로를 바꿀 수 있습니다. npm 의존성에는 추가하지 않았습니다.

## 5. Phase 4 일부 — 샘플 주문·마이페이지 (2026-11-28)

1. **완료 기능**: 인증 후 샘플 주문 확인·체험 완료·상세·내역 화면, 체험 동의, 처리 중 비활성화와 중복 제출 차단, 같은 주문 의도의 재시도 키 유지, 새 의도의 새 키, 응답의 샘플 재고 반영, 로그인 세션별 데이터 격리와 초기화. Phase 4 전체 완료는 아닙니다.
2. **변경 파일**: `src/api/mocks/orders.js`, `src/features/orders/`, `src/hooks/use-sample-commerce.js`, 주문/마이페이지, 상품 카드·상세·옵션, 라우팅, `tests/orders.test.js`, `tests/browser-orders.py`, 기존 상품 브라우저 검사, 이 문서. 변경은 frontend 내부입니다.
3. **결정 근거**: 실제 주문 Controller/DTO가 없고 상품 DTO도 개발 중이므로 임의의 HTTP 계약을 만들지 않았습니다. 화면은 MOCK 체험임을 명시하며 실제 구매 버튼은 제공하지 않습니다. 샘플 서비스는 로그인 세션의 React 메모리에만 존재하며 로그아웃·새로고침 시 초기화됩니다. 주문 의도 객체는 불변 요청과 키를 보유하고 진행 중 Promise/완료 결과를 재사용합니다. 실패 후에도 같은 의도는 같은 키를 유지합니다. 샘플 서비스의 메모리 중복 방지·재고 차감은 실제 서버의 멱등성·락·트랜잭션 보장을 뜻하지 않습니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-orders /private/tmp/kix-frontend-orders origin/develop, npm ci, npm run format/build/lint, npm test, npm run dev -- --host 127.0.0.1 --port 5175 --strictPort, 임시 Python Playwright 환경에서 tests/browser-orders.py 실행. 새 프로젝트 의존성은 없습니다.
5. **검증 결과**: 빌드·린트 성공, Node 테스트 9개 통과. 진행 중 중복 호출, 응답 유실 후 같은 키 재시도/단일 재고 차감, 키 내용 충돌·품절·수량 오류·세션 격리 검증. Chromium에서 인증 필요 이동·체험 동의·동일 이벤트 루프 중복 제출·완료/상세/내역·응답 재고 반영·새로고침/로그아웃 초기화·빈 선택 상태·모바일 확인. 주문 브라우저 pageerror 0개. 브라우저 테스트의 API 인터셉트가 Vite 소스 경로까지 가로채던 오류를 실제 /api 경로로 좁혀 수정 후 통과했습니다. 기존 React Router use client 빌드 경고 1건 유지.
6. **Mock 여부**: 상품과 주문 모두 샘플입니다. 인증은 앱에서 기존 실제 API 코드를 유지하지만 브라우저 테스트에서는 /api/auth/login과 /api/members/me 응답만 가로챘습니다. 제품에 Mock 로그인 기능을 추가하지 않았습니다.
7. **백엔드 상태**: 실제 주문 API/DB를 호출하거나 변경하지 않았습니다. 샘플 입력/결과는 프론트엔드 전용 표시 모델입니다. 실제 연동 시 확인된 DTO·Idempotency-Key 헤더·서버 계산 금액·재고 응답에 맞춰 연결해야 합니다. 현재 HTTP 주문 요청 코드는 없습니다.
8. **확인 필요**: 주문 API 요청·응답, 멱등성 재전송 상태 코드, 주문 상태와 목록/상세 계약, 상품 공개 조회·옵션 DTO. 서버 조회 없는 샘플 내역을 실제 주문이 없는 것으로 표시하지 않고 별도 제목으로 구분했습니다. 기존 백엔드 작업 디렉터리·공통 문서는 수정하지 않았습니다.
9. **다음 작업**: 실제 상품 API가 준비되면 우선 연결하고, 주문 API가 준비되면 샘플과 분리된 실제 주문 흐름 연결. 좋아요·리뷰와 관리자 기능은 아직 미완료입니다. 화면별 승인 리소스도 전달 대기입니다.
10. **권장 커밋**: feat(frontend): 샘플 주문 흐름과 마이페이지 내역 구현.

브라우저 재현: 기존 외부 Python Playwright/Chromium 환경에서 `tests/browser-orders.py`를 실행합니다. 기본 주소는 http://127.0.0.1:5175, `KIX_TEST_BASE_URL`로 변경할 수 있습니다. 캡처는 `KIX_TEST_ARTIFACTS` 또는 /private/tmp/kix-order-artifacts에 저장합니다. 인증 응답은 테스트 내부에서만 가로채며 실제 토큰·계정을 사용하지 않습니다.

## 6. Phase 4 일부 — 샘플 좋아요·리뷰 (2026-11-28)

1. **완료 기능**: 상품 목록/상세의 샘플 좋아요 등록·취소, 마이페이지 좋아요 목록, 샘플 주문 완료 상품의 리뷰 작성·수정·수정 취소, 평점/내용 검증, 마이페이지 리뷰 목록과 상품 이동. 모든 화면에 샘플·현재 세션·초기화 정책을 표시합니다.
2. **변경 파일**: `src/api/mocks/engagement.js`, 샘플 주문 서비스의 구매 여부 조회, `src/features/engagement/`, 샘플 세션 Provider, ProductCard·상품 상세·마이페이지·주문 상세, `src/hooks/use-pending-action.js`, `src/utils/review-validation.js`, `tests/engagement.test.js`, `tests/browser-engagement.py`, 이 문서.
3. **결정 근거**: 좋아요/리뷰 Controller·DTO가 아직 없고 상품 DTO도 개발 중입니다. 임의의 HTTP API 계약은 추가하지 않았습니다. Mock 서비스 응답 기준으로 상태를 갱신하고, 로그인 세션에 묶인 메모리 상태만 사용합니다. 좋아요는 희망 상태 지정으로 중복 등록을 막고 리뷰는 샘플 주문 기록을 확인해 상품당 1개로 제한합니다. 평점은 정수 1~5, 내용은 앞뒤 공백을 제외한 1~1000자입니다(설계 VARCHAR(1000) 참고). 실제 서버 검증을 대체하지 않습니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-engagement /private/tmp/kix-frontend-engagement origin/develop, npm ci, npm run format/build/lint, npm test, npm run dev -- --host 127.0.0.1 --port 5176 --strictPort, 외부 Python Playwright 환경에서 tests/browser-engagement.py 및 기존 상품/주문 브라우저 검사. 새 의존성 없음.
5. **검증 결과**: 빌드·ESLint 통과, Node 테스트 12개 통과. 좋아요 희망 상태 멱등 처리·샘플 반환값 복사 격리·세션 분리, 비구매 리뷰/중복 리뷰/없는 리뷰 수정 거부, 평점·내용 경계 검사 추가. Chromium에서 로그인 이동 시 필터 보존, 중복 좋아요/리뷰 제출, 화면 간 상태 동기화, 좋아요 취소, 주문 후 리뷰 작성, 공백 오류, 수정 취소/저장, HTML 형태 입력의 텍스트 표시, 390/320px 가로 넘침 없음, 로그아웃·다른 계정 초기화 확인. pageerror 0개. 기존 React Router use client 빌드 경고 1건 유지.
6. **Mock 여부**: 주문·좋아요·리뷰는 세션별 가상 데이터입니다. 리뷰는 공개 리뷰가 아니며 다른 회원의 실제 리뷰/좋아요 수를 표시하지 않습니다. 브라우저 검사는 인증 응답만 테스트 내부에서 가로채고 실제 좋아요/리뷰/주문 서버 요청을 보내지 않았습니다. 앱에 Mock 인증을 추가하지 않았습니다.
7. **백엔드 연동**: 실제 인증 호출 코드는 유지. 실제 좋아요·리뷰 연동/DB 저장/서버 인가 검증은 미실행입니다. 샘플의 구매 기록/세션 확인을 실제 접근 제어로 간주하지 않습니다. 실제 연동 시 확인된 Controller·DTO와 서버 권한을 따릅니다.
8. **확인 필요**: 리뷰 삭제는 기능 명세의 CRUD·DELETE 경로와 design-revision-v1.2.md의 MVP 제외 문구가 상충하여 구현하지 않았습니다. 이번 범위는 사용자 요청의 작성·수정입니다. 실제 리뷰 DTO/공개 목록/페이지 응답과 좋아요 상태·목록 계약, 승인 디자인 전달 대기. 백엔드·공통 문서·원래 작업 디렉터리는 수정하지 않았습니다.
9. **다음 작업**: 준비된 실제 상품 API 연결 우선. 관리자 상품·옵션 UI는 실제 API 준비 상태에 맞춰 구현. 실제 주문·좋아요·리뷰 연동과 Phase 4 전체 검증은 아직 미완료입니다.
10. **권장 커밋**: feat(frontend): 샘플 좋아요와 구매 상품 리뷰 구현.

브라우저 재현 스크립트 `tests/browser-engagement.py`의 기본 주소는 http://127.0.0.1:5176입니다. 외부 Python Playwright/Chromium 환경이 필요하며 `KIX_TEST_BASE_URL`, `KIX_TEST_ARTIFACTS`로 변경할 수 있습니다. 테스트 토큰·계정은 가상이며 실제 서버에 전달하지 않습니다. 캡처는 기본 /private/tmp/kix-engagement-artifacts에 생성합니다.

## 7. Phase 5 샘플 UI — 관리자 상품·옵션·재고 (2026-11-28)

1. **완료 기능**: ADMIN 접근 제어, 관리자 샘플 상품 목록·검색·상태 필터·페이징, 등록·수정·논리 삭제와 확인창, 사이즈 옵션 추가·제거·재고 편집, 입력값 검증, 오류·빈 목록·삭제된 상품 안내. 실제 관리자 API 연동 완료는 아닙니다.
2. **변경 파일**: `src/api/mocks/admin-products.js`, `src/features/admin/`, `src/hooks/use-sample-admin.js`, `src/layouts/AdminLayout.jsx`, 관리자 목록/편집 페이지, 라우팅, `src/utils/admin-product-validation.js`, 공통 Modal, `tests/admin-products.test.js`, `tests/browser-admin.py`, SSR 라우팅 검사, 이 문서.
3. **기술 결정**: 관리자 Controller/DTO가 아직 없으므로 임의의 HTTP 계약을 만들지 않았습니다. 관리자 샘플 서비스는 공개 상품 샘플과 분리하며 관리자 라우트를 벗어나거나 새로고침·로그아웃하면 초기화됩니다. 실제 카탈로그를 변경했다고 표시하지 않습니다. 브랜드는 기존 샘플 2개만 선택하며 브랜드 CRUD/이미지 업로드는 추가하지 않았습니다. 삭제는 메모리 레코드의 deleted 표시이며 조회에서 제외합니다. 사이즈 150~350 정수·중복 금지, 가격 1~2147483647, 재고 0~2147483647, 상품명 1~255자 규칙을 DDL/설계에 맞춰 검증합니다. 샘플에는 최소 옵션 1개가 필요하며 실제 관리자 요청 DTO는 추후 확인합니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-admin /private/tmp/kix-frontend-admin origin/develop, npm ci, npm run format, npm run format:check, npm run lint, npm test, npm run build, npm run dev -- --host 127.0.0.1 --port 5177 --strictPort, 외부 Python Playwright 환경에서 관리자·상품·좋아요/리뷰 브라우저 검사. 새 프로젝트 의존성 없음.
5. **검증 결과**: 빌드·ESLint·포맷 검사 성공, Node 테스트 14개 통과. 관리자 생성/수정/재고·옵션 변경/논리 삭제/404, 입력 경계와 중복 사이즈, 공개 상품/다른 관리자 샘플과 격리 검증. Chromium에서 게스트 로그인 이동·USER 거부·ADMIN CRUD·옵션 추가/제거·재고·검색/필터/페이징·삭제 확인/Escape 취소·삭제 후 404·관리자 이탈 초기화 확인. 390/320px 입력·목록의 가로 넘침 없음. Modal을 화면 중앙·여백·최대 높이·내부 스크롤·보조 닫기 버튼으로 보완하고 재검증했습니다. 관리자 pageerror 0개. 기존 상품 및 주문 후 좋아요·리뷰 브라우저 회귀 검사도 통과. 기존 React Router use client 빌드 경고 1건 유지.
6. **Mock 여부**: 관리자 변경은 별도 메모리에만 반영됩니다. 사용자 샘플·주문 재고나 DB를 변경하지 않습니다. UI에 관리자 체험·분리·초기화 정책을 명시했습니다. 테스트 인증만 브라우저에서 가로채며 앱에 Mock 인증이나 관리자 승격 기능을 추가하지 않았습니다.
7. **백엔드 연동**: 실제 ADMIN 인증은 기존 me 응답의 role을 따릅니다. 프론트 접근 제어는 UX이며 서버 인가의 대체가 아닙니다. 실제 관리자 API 요청·DB 저장·서버 권한/재고 동시성 검증은 미실행입니다. 상품 조회 DTO·Service가 백엔드에서 개발 중이며 준비된 Controller 없이 연동 경로를 확정하지 않았습니다.
8. **확인 필요**: 관리자 상품·옵션·재고 API 계약과 논리 삭제·옵션 삭제 정책, 브랜드 목록, 공개 조회 권한. 실제 운영에서는 관리자 변경이 공개 상품/주문 재고에 반영되어야 하며 현재 샘플의 분리는 UI 검증 목적입니다. 승인 시안·이미지·폰트 전달 대기. 백엔드와 공통 문서·원래 작업 디렉터리는 수정하지 않았습니다.
9. **다음 작업**: 준비된 실제 상품 조회 API 연동 우선. 이후 주문·좋아요·리뷰·관리자 API 연결과 실제 인증/인가·주문/재고 오류 검증, 승인 디자인 적용. Phase 5는 샘플 UI만 완료했으며 실제 CRUD 통합은 미완료입니다.
10. **권장 커밋**: feat(frontend): 관리자 샘플 상품 옵션 재고 관리 구현.

`tests/browser-admin.py`는 외부 Python Playwright/Chromium 환경에서 실행합니다. 기본 주소 http://127.0.0.1:5177, 환경변수 KIX_TEST_BASE_URL/KIX_TEST_ARTIFACTS로 변경 가능. 캡처 기본 위치는 /private/tmp/kix-admin-artifacts입니다. 테스트 인증 응답만 사용하고 실제 관리자 서버 요청을 보내지 않습니다.

## 8. Phase 7 일부 — 상품 목록·상세 API 선택 연동 (2026-11-28)

1. **완료 기능**: 현재 로컬 Controller·DTO에 맞춘 상품 목록/상세 읽기 모드, 페이지·상품 응답 변환/검증, 목록 요약과 상세 옵션 분리, 서버 soldOut/판매 상태 표시, 이미지 표시/실패 대체 UI. 실제 상품에서는 주문·좋아요·리뷰를 준비 상태로 두고 샘플 동작에 연결하지 않습니다.
2. **변경 파일**: `.env.example`, `src/api/{products-api,product-reader,product-response}.js`, 상품 요약/이미지 URL/선택 유틸리티, ProductCard/Image/Options·홈 상품·목록/상세, 샘플 재고 Provider, 관련 단위 테스트와 이미지/API fixture/실서버 읽기 브라우저 검사, 이 문서.
3. **결정 근거**: 작업 중 로컬 백엔드의 GET /api/products 및 GET /api/products/{id} Controller와 GET 공개 조회 정책을 확인했습니다. 목록 쿼리는 keyword, brandId, page, size이며 서버가 id 내림차순을 적용합니다. PageResponse의 content/page/size/totalElements/totalPages를 UI 모델로 변환합니다. 목록 응답에는 options가 없으므로 옵션 배열 없이 soldOut으로 카드를 렌더링합니다. 숫자 ID가 안전 정수 범위를 넘으면 거부하고, 문자열 ID는 정밀도를 보존합니다. 오류를 빈 목록이나 Mock으로 대체하지 않습니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-product-contract /private/tmp/kix-frontend-product-contract origin/develop, npm ci, npm run format/lint/build/format:check, npm test, VITE_PRODUCT_DATA_SOURCE=api npm run build. Mock 5178 및 API 모드 5179 개발 서버, 외부 Python Playwright 검사, curl로 로컬 /api/products GET. Vite는 동일 프로젝트 중복 개발 프로세스를 제한하므로 모드 변경 시 기존 서버를 종료한 뒤 재실행했습니다.
5. **검증 결과**: Node 테스트 20개, 린트·Mock/API 두 모드 빌드 성공. 응답 변환·잘못된 응답 거부·Controller 쿼리 전달·목록/상세 재고 표시 검사 추가. Chromium fixture로 검색/브랜드 ID 유지/페이징·Bearer·401·500 재시도·잘못된 응답·빈 목록·범위 초과 페이지·상세/404·실상품 샘플 버튼 비노출·320px을 확인했습니다. 이미지 검사는 테스트 내부의 로컬 SVG만 사용해 정상/404/지원하지 않는 URL 대체를 확인했습니다. 기본 Mock 상품·주문 브라우저 회귀 검사 통과. 기존 React Router use client 빌드 경고 1건 유지.
6. **Mock/fixture/실서버 구분**: 기본 모드는 여전히 mock입니다. API fixture 검사는 실제 서버 검증이 아닙니다. 별도 `tests/browser-product-live.py`는 실제 로컬 서버 + Vite 프록시에서 목록 HTTP 200, totalElements=0, 렌더링 0개 및 /products/1 HTTP 404를 확인했습니다. GET만 실행했고 DB에 데이터를 추가하지 않았습니다. 실데이터가 있는 목록/정상 상세·실제 상품 이미지·브랜드 필터 결과는 미검증입니다.
7. **실제 연동 설정**: `.env.example` 참고. 로컬 `.env`에 VITE_PRODUCT_DATA_SOURCE=api를 지정하거나 `VITE_PRODUCT_DATA_SOURCE=api npm run dev`로 실행합니다. API 기본 주소 /api, 개발 프록시 http://localhost:8080 유지. 빌드에도 같은 환경변수를 지정해야 하며 빌드 후 런타임 변수만 바꿔 모드가 전환되지는 않습니다. 실제 환경변수 파일·운영/배포 설정은 수정하지 않았습니다.
8. **개발자 확인 사항**: 현재 ProductOptionResponse의 JSON 필드는 sizeMn이며 Entity/UI는 sizeMm입니다. 현재 변환기는 실제 sizeMn을 명시적으로 매핑합니다. 백엔드에서 sizeMm으로 정정한다면 변환기·fixture도 함께 갱신해야 합니다. 브랜드 목록 API가 없어 실제 모드의 브랜드 선택 UI는 준비 상태이며 URL brandId는 확인된 Controller에 전달할 수 있습니다. 실제 상품으로 샘플 주문/좋아요/리뷰 요청을 하지 않습니다. 로컬 Controller는 백엔드 개발 중 코드 기준이므로 배포·병합된 백엔드에서 계약을 다시 확인해야 합니다.
9. **다음 작업**: 실제 상품 데이터가 준비되면 성공 상세·옵션·검색·브랜드·이미지 검증. 백엔드 계약 확정 후 세부 필드 정리, 실제 주문/좋아요/리뷰/관리자 연동. 승인 디자인 리소스 적용 대기. Phase 7 전체 완료는 아닙니다.
10. **권장 커밋**: feat(frontend): 상품 조회 API 선택 연동과 응답 표시 처리.

새 프로젝트 의존성은 없고 백엔드·공통 문서·기존 작업 공간은 수정하지 않았습니다. 이미지 URL은 루트 상대 경로 또는 자격 증명이 없는 HTTP(S)만 허용하고 로딩 실패 시 준비 중 UI로 대체합니다. 실제 앱에 임의 상품 이미지나 외부 이미지 호스트를 추가하지 않았습니다.

검사 재현: 기본 Mock 모드에서 tests/browser-products.py, tests/browser-orders.py, tests/browser-product-images.py를 사용합니다(기본 이미지 검사 포트 5178). API 모드에서는 tests/browser-product-api.py(테스트 내부 응답 fixture)와 tests/browser-product-live.py(실행 중인 실제 백엔드 필요)를 사용합니다(기본 포트 5179). 외부 Python Playwright/Chromium 환경과 KIX_TEST_BASE_URL 설정은 앞 절과 같습니다. API fixture 검사와 실서버 검사를 혼동하지 마세요.

## 9. 인증·라우팅 품질 보완 (2026-11-28)

1. **완료 기능**: 로그인/회원가입 화면 이탈 시 AbortController로 진행 요청 취소 및 늦은 UI 갱신 방지, 취소된 로그인 세션 저장 방지, 토큰 응답 수신 시점 기준 만료 계산, 화면 렌더링 오류 복구 UI, 경로별 페이지 제목·본문 포커스, 검색 제출 후 입력/버튼 포커스 복원, 리뷰 앵커 키보드 포커스.
2. **변경 파일**: `src/api/auth-api.js`, `src/features/auth/AuthProvider.jsx`, `src/pages/AuthPage.jsx`, `src/pages/ProductsPage.jsx`, `src/components/ScreenErrorBoundary.jsx`, `src/routes/NavigationEffects.jsx`, `src/utils/page-title.js`, main/AppRoutes, 리뷰 앵커, `tests/browser-auth-navigation.py`, 이 문서.
3. **결정 근거**: 브라우저 검사에서 검색 Enter 제출 후 keyed 결과 컴포넌트가 재생성되며 포커스를 잃는 문제를 확인했습니다. 결과 상태 초기화는 유지하며 History의 공개 focusTarget 메타데이터로 제출 요소에 포커스를 복원합니다. 경로 변경 시 본문, 같은 경로 검색 시 입력 요소를 대상으로 하고 POP 이동은 강제 상단 스크롤을 하지 않습니다. 로그인 성공은 샘플 경계 remount 전에 완료 요청의 취소 소유권을 해제해 정상 이동을 유지합니다. 서버 회원가입 요청의 클라이언트 취소가 서버 처리 롤백을 보장하는 것은 아닙니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-quality /private/tmp/kix-frontend-quality origin/develop, npm ci, npm run format, npm run lint, npm test, npm run build, npm run format:check, npm run dev -- --host 127.0.0.1 --port 5180 --strictPort, 외부 Python Playwright 품질·기존 좋아요/리뷰·관리자 브라우저 검사. 새 의존성 없음.
5. **검증 결과**: 빌드·ESLint·포맷 검사 성공, 기존 Node 테스트 20개 통과. Chromium 테스트 인증 응답으로 지연된 me 요청 취소/늦은 로그인·이동 방지, 중복 로그인 제출, 로그인 401, 가입 409/성공 안내, 1초 만료 응답, 정상 로그인/로그아웃, 메모리 저장 정책 확인. 제목·본문 포커스·검색 입력 포커스를 확인했습니다. 별도 테스트 페이지에서 렌더 오류를 의도적으로 주입해 스택/오류 문자열을 사용자에게 표시하지 않고 일반 안내·제목 포커스·홈 이동 복구·390px 가로 넘침 없음을 확인했습니다. 정상 흐름의 pageerror 0개. 기존 React Router use client 빌드 경고 1건 유지.
6. **Mock 구분**: 이번 인증·가입 검사는 브라우저 내부에서만 응답을 가로챘습니다. 실제 회원을 만들거나 실서버 로그인·만료를 검증하지 않았습니다. 앱의 실제 인증 호출 코드는 유지했고 Mock 인증을 추가하지 않았습니다. 주문/리뷰/관리자 데이터는 기존 샘플입니다.
7. **백엔드 상태**: 추가 주문·좋아요·리뷰·관리자 API와 실상품 데이터는 아직 준비 대기입니다. 기존 상품 API 선택 모드와 sizeMn 매핑은 유지합니다. 서버 인가·실제 주문 연동 완료로 기록하지 않습니다.
8. **확인 사항**: 화면 오류로 하위 UI가 해제되면 샘플 메모리도 초기화될 수 있습니다. 다시 불러오기는 로그인 상태도 초기화한다는 안내를 표시합니다. 실제 서버 저장 데이터의 취소/롤백 기능을 추가한 것이 아닙니다. 백엔드·공통 문서·원래 작업 공간은 수정하지 않았습니다.
9. **다음 작업**: 백엔드 API와 실상품 데이터 준비 후 실제 성공 상세·옵션·주문 등 통합 검증. 승인 디자인 리소스 전달 후 적용. 현재까지의 샘플/fixture 결과를 운영 통합 완료로 간주하지 않습니다.
10. **권장 커밋**: fix(frontend): 인증 요청 생명주기와 탐색 오류 복구 보완.

`tests/browser-auth-navigation.py`는 기본 Mock 서버 http://127.0.0.1:5180에서 실행합니다. 기존 외부 Python Playwright/Chromium 환경을 사용하고 KIX_TEST_BASE_URL/KIX_TEST_ARTIFACTS로 변경할 수 있습니다. 화면 오류는 테스트 내부 모듈 응답에서만 주입하며 앱에 오류 유발 경로나 인증 우회 기능을 추가하지 않았습니다.

## 10. 상품 옵션 계약 수정 — sizeMm (2026-11-28)

1. **완료 기능**: 실제 상품 상세의 사이즈 응답을 백엔드 수정 후 필드 sizeMm으로 읽도록 수정했습니다.
2. **변경 파일**: src/api/product-response.js, tests/product-response.test.js, tests/browser-product-api.py, 이 문서.
3. **결정 근거**: 백엔드 커밋 9de3860에서 ProductOptionResponse의 sizeMn 오타가 sizeMm으로 수정되었습니다. 이전 필드의 자동 별칭은 두지 않고 현재 계약을 따릅니다. 이전 필드만 제공하는 응답은 오류로 처리합니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-size-mm /private/tmp/kix-frontend-size-mm origin/develop, npm ci, npm run format, npm run lint, npm test, npm run format:check, VITE_PRODUCT_DATA_SOURCE=api npm run build, API 모드 Vite 5181 실행, 외부 Python Playwright의 API fixture/실서버 스크립트, 로컬 curl GET을 실행했습니다.
5. **검증 결과**: API 모드 빌드·ESLint·포맷 검사와 Node 테스트 20개 통과. sizeMm 응답의 정상 상세·사이즈 선택을 포함한 API fixture 브라우저 검사 통과. 이전 sizeMn 필드만 제공하는 잘못된 응답은 기존 부정 테스트로 거부를 확인했습니다. 실서버 스크립트는 프록시 HTTP 502로 실패했고 직접 8080 GET에서도 연결 거부(HTTP 000)를 확인하여 현재 실서버 재검증은 미완료입니다. 백엔드를 직접 실행하거나 DB를 변경하지 않았습니다. 기존 React Router use client 빌드 경고 1건 유지.
6. **Mock 구분**: 기본 Mock의 옵션은 이미 sizeMm이므로 기존 샘플 데이터 변경은 없습니다. 브라우저 응답 fixture는 실제 서버 상품 데이터와 구분합니다.
7. **백엔드 연동**: 실제 Controller·DTO는 읽기만 했습니다. 운영/로컬 DB 데이터 삽입이나 백엔드 테스트 수정은 하지 않았습니다.
8. **확인 사항**: 새 백엔드와 프론트 변환기를 함께 사용해야 합니다. 실상품 정상 상세·이미지 검증에는 데이터가 필요합니다.
9. **다음 작업**: 실제 데이터와 후속 API가 준비되면 통합 검증을 이어갑니다. 승인 디자인 리소스도 전달 대기입니다.
10. **권장 커밋**: fix(frontend): 상품 옵션 sizeMm 응답 계약 반영.

## 11. 실상품 읽기 검증 보완 (2026-11-28)

1. **완료 작업**: tests/browser-product-live.py가 고정 /products/1 대신 실제 목록의 첫 상품 ID로 상세를 검사하도록 보완했습니다. 목록 이름/링크/상태, 상세 가격·브랜드·sizeMm/재고·품절 선택 제한·수량, 검색+brandId, 페이지 범위 복구, 없는 상품, 390/320px과 GET 전용 검사를 추가했습니다.
2. **변경 파일**: tests/browser-product-live.py와 이 문서만 변경. 앱 동작·API 호출 구현·백엔드·DB·공통 문서 변경 없음.
3. **결정 근거**: 목록에 상품이 있어도 ID 1이 없으면 정상 상세를 검증하지 못하던 검사 한계를 해결했습니다. 상품이 없으면 빈 화면까지만 확인하고 complete=false/종료 코드 2로 끝납니다. 실서버/fixture 결과를 별도 mode로 기록하고 실제 확인한 옵션·이미지 유무도 보고합니다.
4. **실행 명령**: git fetch origin, git worktree add -b feature/frontend-live-verification /private/tmp/kix-frontend-live-verification origin/develop, npm ci, API 모드 Vite 5182 실행, 외부 Python Playwright의 --fixture-self-test 및 --fixture-self-test --fixture-empty 실행. 로컬 8080 curl GET에서는 연결 거부를 확인했습니다.
5. **검증 결과**: 정상 contract fixture의 검사 경로와, 빈 fixture가 미완료로 끝나는 경로를 각각 검사했습니다. 이는 실서버 통합 성공이 아닙니다. 현재 백엔드 실행 주소 확인이 필요해 실제 데이터 검증은 대기 중입니다. 결과는 각각 KIX_TEST_ARTIFACTS/read-results.json에 저장하며 사용자 토큰·비밀번호는 기록하지 않습니다.
6. **Mock 구분**: --fixture-self-test에서만 명세 3장의 형태를 따르는 가상 응답을 테스트 내부에서 가로챕니다. 이 모드는 mode=fixture-self-test로 출력하며 실제 서버 성공으로 표시하지 않습니다. --fixture-empty는 해당 모드에서만 허용하고 예상 종료 코드는 2입니다. 앱에 가상 서버나 DB seed를 추가하지 않았습니다.
7. **실서버 상태**: 현재 http://127.0.0.1:8080에 연결되지 않습니다. 실행 중인 백엔드 주소 또는 개발자 세션에서의 실행이 필요합니다. 이 스크립트는 백엔드를 시작하거나 상품/회원/주문 데이터를 생성하지 않습니다.
8. **확인 사항**: 실제 상품이 있어도 첫 상품의 선택 가능 옵션·재고 0 옵션·이미지 유무에 따라 검증 가능한 범위가 다릅니다. JSON의 detail_coverage로 이를 표시합니다. 승인 이미지가 없으면 실제 이미지 검증 완료로 간주하지 않습니다.
9. **다음 작업**: 백엔드가 실행되면 fixture 옵션 없이 실제 목록/상세를 검사하고 미확인 상태를 업데이트합니다. 주문·좋아요·리뷰·관리자는 후속 API 준비 대기입니다.
10. **권장 커밋**: test(frontend): 실상품 기반 읽기 검증과 결과 구분 보완.

실제 검사 예시(backend 별도 실행 필요):

```sh
KIX_TEST_BASE_URL=http://127.0.0.1:5182 python tests/browser-product-live.py
```

외부 Python Playwright/Chromium 환경이 필요합니다. API 모드 프론트엔드가 실행 중이어야 하며 테스트는 GET만 수행합니다. 보고서 기본 경로는 /private/tmp/kix-product-live-artifacts/read-results.json이고 KIX_TEST_ARTIFACTS로 변경할 수 있습니다. 상품 없음/서버 미실행/검사 실패 시 종료 코드 2를 성공으로 기록하지 마세요.

### 11.1 실제 서버 실행 후 GET 검증 결과 (2026-11-28)

개발자가 백엔드를 실행한 뒤 fixture 옵션 없이 재검증했습니다. 실제 http://127.0.0.1:8080과 API 모드 Vite 5182 프록시를 사용했습니다. 앱·백엔드·DB 데이터 변경은 없습니다.

- 실제 목록 HTTP 200, 상품 3개(ID 16/15/14)를 확인했습니다. 목록에서 받은 ID로 상세·가격·브랜드·sizeMm 순서/재고를 검사했습니다.
- browser-product-live.py 결과: mode=live-read, complete=true, GET 전용, pageerror 0개. 실제 검색+brandId, 페이지 범위 초과 복구와 없는 상품 404, 390/320px 검증 통과.
- 추가 읽기 검사: ID 16은 STOPPED/옵션 없음, ID 15는 전체 품절/옵션 2개 선택 불가, ID 14는 판매 중/옵션 2개 중 재고 있는 1개 선택 가능·품절 1개 차단. ID 14에서 수량 증가가 실제 재고 상한까지만 허용되는 것을 확인했습니다. 실제 주문 버튼은 비활성화입니다.
- 잘못된 brandId=abc의 실제 응답 400도 확인했습니다. 페이지 오류는 0개입니다.
- 세 상품 모두 imageUrl이 null이므로 이미지 준비 중 대체 화면만 확인했습니다. 실제 상품 이미지 검증은 미완료입니다.
- 모든 API 요청은 GET이며 실제 회원가입·주문·재고 변경을 수행하지 않았습니다. 확인용 수량 변경은 브라우저 UI 상태만 변경합니다.
- 실행: curl GET 목록, 기존 Python Playwright 실서버 스크립트와 임시 전체 상품 읽기 검사. 결과 JSON/모바일 캡처는 /private/tmp/kix-live-product-results/에 저장했습니다. 상품별 검사에는 별도 임시 스크립트를 사용했고 제품에 테스트용 기능을 추가하지 않았습니다.

이번 결과로 이전 절의 서버 연결 대기는 해소되었습니다. 실제 상품 조회·상세·옵션·검색·필터·오류의 읽기 통합을 확인했으며, 실제 이미지와 주문·좋아요·리뷰·관리자 쓰기 통합은 여전히 후속 작업입니다. 앱 코드 변경이 없어 빌드/기존 단위 테스트는 이번 기록 작업에서 반복하지 않았습니다.


## 실제 주문·좋아요·리뷰·댓글·관리자 API 연동 (2026-11-30)

기본 `api` 모드에서는 서버 데이터를 사용합니다. `VITE_PRODUCT_DATA_SOURCE=mock`은 별도의 샘플 체험이며 실제 주문·리뷰·좋아요와 섞이지 않습니다. 관리자 모드는 기본적으로 상품 모드를 따르고 `VITE_ADMIN_DATA_SOURCE=api|mock`으로 명시할 수 있습니다. JWT는 React 메모리에만 저장되며 새로고침하면 다시 로그인해야 합니다.

로컬 화면을 배포 API에 연결하려면 `frontend/`에서 실행합니다. 8081 서버는 사용하지 않습니다.

```bash
API_PROXY_TARGET=https://kix.n-e.kr VITE_PRODUCT_DATA_SOURCE=api npm run dev -- --host 127.0.0.1 --port 5188
```

- 주문: 옵션 선택 → 확인 → 실제 POST, 같은 구매 시도의 재시도는 같은 Idempotency-Key를 유지합니다. 서버가 반환한 금액으로 상세·내역을 표시하고 404/409는 최신 옵션 재선택으로 안내합니다.
- 좋아요: 상품 상세의 liked/likeCount와 멱등 PUT/DELETE, 마이페이지 내 좋아요 목록을 사용합니다.
- 리뷰: 공개 목록·구매 회원 작성·본인 수정/삭제·내 리뷰 목록을 연결했습니다. 판매 중지 상품의 내 리뷰도 마이페이지에서 수정·삭제할 수 있습니다.
- 댓글: 리뷰별로 펼쳐 공개 목록·페이징을 조회하고 로그인 회원이 작성·본인 수정/삭제합니다. 리뷰 삭제 확인에는 댓글도 함께 지워진다는 안내가 있습니다.
- 관리자: 서버 브랜드·판매 중지를 포함한 목록·등록·수정·옵션 추가·재고 증감·논리 삭제를 연결했습니다. 기존 옵션의 삭제는 지원하지 않습니다. 일부 요청만 저장된 경우 최신 상품을 다시 조회하기 전 재저장을 막습니다.

검증 결과: 단위 테스트 31개, lint, 프로덕션 빌드 통과. `browser-order-api.py`, `browser-engagement-api.py`, `browser-admin-api.py`의 계약 기반 브라우저 테스트도 통과했습니다. 이 세 스크립트의 쓰기 요청은 가상 응답으로 가로채므로 실서버 검증과 구분합니다.

`browser-live-commerce.py`는 **명시적으로 허용한 경우에만** 실행하는 배포 API 검증입니다. 이번에는 `https://kix.n-e.kr`로 프록시한 로컬 화면에서 실제 가입·로그인·주문·같은 키 재전송·좋아요·리뷰/댓글 CRUD·마이페이지와 1440/390/320px 화면 검증이 통과했고 브라우저 오류는 0건이었습니다. 검증용 회원 id=2, 상품 id=7의 수량 1 주문 id=1이 남습니다(주문 취소·회원 삭제 API 없음). 테스트 좋아요·리뷰·댓글은 제거했습니다. 개인 테스트 비밀번호는 저장소에 기록하지 않습니다. 재실행하면 새 회원·주문이 생기므로 일반 CI에 넣지 않습니다.

```bash
KIX_LIVE_WRITE_TEST=1 KIX_TEST_BASE_URL=http://127.0.0.1:5188 \
PLAYWRIGHT_BROWSERS_PATH=/private/tmp/kix-playwright-browsers \
/private/tmp/kix-browser-python/bin/python tests/browser-live-commerce.py
```

관리자 실서버 쓰기는 검증용 ADMIN 계정이 없어 실행하지 않았습니다. 관리자 CRUD와 stockDelta·브랜드 선택 유지는 계약 기반 브라우저 테스트로 확인했고, 배포 서버에서 무인증 401·일반 회원 403을 확인했습니다.
