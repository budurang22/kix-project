import { Link } from 'react-router';
import { useState } from 'react';
import HomeProducts from '../features/products/HomeProducts.jsx';

export default function HomePage() {
  const [imageFailed, setImageFailed] = useState(false);

  return (
    <>
      <section className="hero-banner" aria-labelledby="home-title">
        {!imageFailed ? (
          <picture className="hero-banner__media">
            <source
              media="(max-width: 639px)"
              srcSet="/images/banners/hero-mobile.webp"
            />
            <img
              src="/images/banners/hero-desktop.webp"
              alt=""
              className="hero-banner__image"
              onError={() => setImageFailed(true)}
            />
          </picture>
        ) : (
          <div
            aria-hidden="true"
            className="hero-banner__media bg-[radial-gradient(ellipse_at_80%_50%,#343434_0%,#090909_65%)]"
          />
        )}
        <div className="hero-banner__copy">
          <p className="hero-banner__eyebrow">LIMITED SNEAKERS &amp; FASHION</p>
          <h1 id="home-title" className="hero-banner__title">
            GET YOUR
            <br />
            NEXT KICKS.
          </h1>
          <p className="hero-banner__description">
            한정된 스니커즈와 프리미엄 패션 아이템을 지금 KIX에서 만나보세요.
          </p>
          <Link
            to="/products"
            className="mt-6 inline-flex min-h-11 items-center gap-3 rounded-full bg-accent px-6 py-3 font-bold text-primary hover:bg-[#c7ed24]"
          >
            상품 탐색
            <span aria-hidden="true">→</span>
          </Link>
        </div>
      </section>
      <HomeProducts />
    </>
  );
}
