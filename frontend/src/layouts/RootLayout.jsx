import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { useAuth } from '../hooks/use-auth.js';
import Button from '../components/Button.jsx';

export default function RootLayout() {
  const { session, logout } = useAuth();
  const navigate = useNavigate();

  function handleSearch(event) {
    event.preventDefault();
    const query = new FormData(event.currentTarget).get('q').trim();
    navigate('/products?q=' + encodeURIComponent(query));
  }

  return (
    <div className="min-h-screen">
      <a className="skip-link" href="#main">
        본문 바로가기
      </a>
      <header className="bg-primary text-background">
        <div className="page-shell flex flex-wrap items-center justify-between gap-x-8 gap-y-3 py-4 sm:py-5">
          <Link to="/" aria-label="KIX 홈" className="shrink-0">
            <img
              src="/images/brand/logo-white.svg"
              alt="KIX."
              className="h-auto w-[76px] sm:w-[96px]"
              width="224"
              height="76"
            />
          </Link>
          <nav
            aria-label="주 메뉴"
            className="flex items-center gap-4 text-sm sm:gap-7"
          >
            <NavLink to="/products" className="py-3 font-bold">
              상품
            </NavLink>
            <Link
              to="/#brands"
              className="hidden py-3 font-bold sm:inline-block"
            >
              브랜드
            </Link>
            {session && (
              <NavLink to="/my" className="py-3 font-bold">
                마이페이지
              </NavLink>
            )}
            {session?.member.role === 'ADMIN' && (
              <NavLink to="/admin" className="py-3 font-bold">
                관리자
              </NavLink>
            )}
            {session ? (
              <Button
                variant="secondary"
                className="min-h-11 border-white/50 bg-transparent px-3 text-background hover:bg-white/10"
                onClick={logout}
              >
                로그아웃
              </Button>
            ) : (
              <Link to="/login" className="py-3 font-bold">
                로그인
              </Link>
            )}
          </nav>
          <form
            role="search"
            onSubmit={handleSearch}
            className="flex w-full gap-2 sm:ml-auto sm:w-auto sm:min-w-64 sm:max-w-sm sm:flex-1 sm:justify-end"
          >
            <label className="sr-only" htmlFor="global-product-search">
              상품명 검색
            </label>
            <input
              id="global-product-search"
              name="q"
              aria-label="상품명 검색"
              placeholder="원하는 상품을 검색해 보세요"
              className="min-h-11 min-w-0 flex-1 rounded-full border border-white/20 bg-white/10 px-4 text-sm text-background placeholder:text-white/65 focus:bg-white/15 sm:max-w-xs"
              maxLength={100}
            />
            <button
              type="submit"
              className="min-h-11 rounded-button px-3 text-sm font-bold text-background hover:bg-white/10"
            >
              검색
            </button>
          </form>
        </div>
      </header>
      <main
        id="main"
        tabIndex={-1}
        className="page-shell min-h-[65vh] py-6 sm:py-10"
      >
        <Outlet />
      </main>
      <footer className="mt-16 bg-surface px-4 py-10">
        <div className="page-shell flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <img
              src="/images/brand/logo-black.svg"
              alt="KIX."
              className="h-auto w-[78px]"
              width="224"
              height="76"
            />
            <p className="mt-4 text-xs font-bold tracking-[0.15em]">
              LIMITED SNEAKERS &amp; FASHION
            </p>
          </div>
          <p className="max-w-xl text-xs leading-relaxed text-secondary">
            포트폴리오 데모 · 실제 결제 및 배송을 제공하지 않습니다. 상품
            이미지는 AI 생성 데모 이미지이며 공식 제품 사진이 아닙니다.
          </p>
        </div>
      </footer>
    </div>
  );
}
