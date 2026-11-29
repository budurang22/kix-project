import { useCallback, useEffect } from 'react';
import { Link, useLocation } from 'react-router';
import {
  listAllProducts,
  listProducts,
  productBrands,
  productDataSource,
} from '../../api/products-api.js';
import { useResource } from '../../hooks/use-resource.js';
import { Loading, ErrorState, EmptyState } from '../../components/Feedback.jsx';
import ProductCard from './ProductCard.jsx';

export default function HomeProducts() {
  const location = useLocation();
  const load = useCallback(() => listProducts({ size: 20 }), []);
  const { data, error, retry } = useResource(load);
  const loadBrandProducts = useCallback(
    () =>
      productDataSource === 'api'
        ? listAllProducts({ size: 20 })
        : Promise.resolve([]),
    [],
  );
  const {
    data: brandProducts,
    error: brandError,
    retry: retryBrands,
  } = useResource(loadBrandProducts);
  const brands =
    productDataSource === 'api'
      ? Array.from(
          new Map(
            (brandProducts || []).map((product) => [
              product.brandId,
              { id: product.brandId, name: product.brand },
            ]),
          ).values(),
        )
      : productBrands.map((brand) => ({ id: brand, name: brand }));
  const brandCatalogReady =
    productDataSource !== 'api' || brandProducts !== null || !!brandError;

  useEffect(() => {
    if (
      location.pathname !== '/' ||
      location.hash !== '#brands' ||
      !brandCatalogReady
    )
      return;
    const frame = requestAnimationFrame(() => {
      document
        .getElementById('brands')
        ?.scrollIntoView({ behavior: 'instant', block: 'start' });
    });
    return () => cancelAnimationFrame(frame);
  }, [location.pathname, location.hash, brandCatalogReady]);

  return (
    <div className="space-y-14 py-12 sm:space-y-20 sm:py-16">
      <section id="brands" aria-labelledby="brand-heading">
        <div className="mb-5 flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-secondary">
              BROWSE BY BRAND
            </p>
            <h2
              id="brand-heading"
              className="mt-2 text-2xl font-black sm:text-3xl"
            >
              브랜드 탐색
            </h2>
          </div>
          <Link
            to="/products"
            className="min-h-11 py-3 text-sm font-bold underline underline-offset-4"
          >
            모든 상품 보기
          </Link>
        </div>
        {productDataSource === 'api' && brandError ? (
          <ErrorState message={brandError.message} onRetry={retryBrands} />
        ) : productDataSource === 'api' && !brandProducts ? (
          <Loading>브랜드 목록을 불러오는 중입니다.</Loading>
        ) : brands.length ? (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            {brands.map((brand) => (
              <Link
                key={brand.id}
                to={
                  productDataSource === 'api'
                    ? '/products?brandId=' + encodeURIComponent(brand.id)
                    : '/products?brand=' + encodeURIComponent(brand.name)
                }
                className="flex min-h-20 items-center justify-between rounded-card border border-border bg-surface px-5 py-4 transition-colors hover:bg-[#eaeaea] sm:px-6"
              >
                <span className="text-lg font-black">{brand.name}</span>
                <span aria-hidden="true" className="text-xl">
                  →
                </span>
              </Link>
            ))}
          </div>
        ) : (
          <EmptyState>탐색할 브랜드가 없습니다.</EmptyState>
        )}
      </section>

      <section aria-labelledby="home-products-heading">
        <div className="mb-6 flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-secondary">
              DISCOVER KIX
            </p>
            <h2
              id="home-products-heading"
              className="mt-2 text-2xl font-black sm:text-3xl"
            >
              상품 탐색
            </h2>
          </div>
          <span className="text-xs text-secondary">
            {productDataSource === 'mock'
              ? 'MOCK · 샘플 데이터'
              : '실제 상품 API'}
          </span>
        </div>
        {error ? (
          <ErrorState message={error.message} onRetry={retry} />
        ) : !data ? (
          <Loading />
        ) : !data.items.length ? (
          <EmptyState>등록된 상품이 없습니다.</EmptyState>
        ) : (
          <>
            <div className="product-grid">
              {data.items.slice(0, 4).map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
            <Link
              to="/products"
              className="mx-auto mt-8 flex min-h-11 w-fit items-center justify-center rounded-button border border-primary px-6 py-3 font-bold hover:bg-surface"
            >
              상품 전체 보기
            </Link>
          </>
        )}
      </section>
    </div>
  );
}
