import { useCallback, useEffect } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router';
import {
  listAllProducts,
  listProducts,
  productBrands,
  productDataSource,
} from '../api/products-api.js';
import { useResource } from '../hooks/use-resource.js';
import { parseProductPage } from '../utils/product-selection.js';
import { Loading, EmptyState, ErrorState } from '../components/Feedback.jsx';
import Pagination from '../components/Pagination.jsx';
import ProductCard from '../features/products/ProductCard.jsx';

export default function ProductsPage() {
  const [params] = useSearchParams();
  const location = useLocation();
  useEffect(() => {
    const target = location.state?.focusTarget;
    if (
      ['product-search', 'product-brand', 'product-filter-submit'].includes(
        target,
      )
    ) {
      document.getElementById(target)?.focus({ preventScroll: true });
    }
  }, [location.key, location.state]);

  const query = params.get('q') || '';
  const brand =
    params.get(productDataSource === 'api' ? 'brandId' : 'brand') || '';
  const page = parseProductPage(params.get('page'));
  return (
    <ProductResults
      key={JSON.stringify([query, brand, page])}
      query={query}
      brand={brand}
      page={page}
    />
  );
}

function ProductResults({ query, brand, page }) {
  const [, setParams] = useSearchParams();
  const load = useCallback(
    () =>
      listProducts({
        query,
        ...(productDataSource === 'api'
          ? { brandId: brand, size: 20 }
          : { brand }),
        page,
      }),
    [query, brand, page],
  );
  const { data, error, retry } = useResource(load);

  function handleFilter(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const brandKey = productDataSource === 'api' ? 'brandId' : 'brand';
    setParams(
      { q: fields.get('q').trim(), [brandKey]: fields.get(brandKey) || '' },
      {
        state: { focusTarget: document.activeElement?.id || 'product-search' },
      },
    );
  }

  function handleBrandChange(value) {
    const brandKey = productDataSource === 'api' ? 'brandId' : 'brand';
    setParams({ q: query, [brandKey]: value });
  }

  return (
    <section aria-labelledby="products-heading">
      <div className="mb-8 flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="mb-2 text-xs font-bold tracking-[0.18em] text-secondary">
            ALL SNEAKERS
          </p>
          <h1 id="products-heading" className="text-3xl font-black sm:text-4xl">
            상품 탐색
          </h1>
        </div>
        <p className="text-sm text-secondary">
          {productDataSource === 'api'
            ? '실제 상품 API'
            : 'MOCK · 샘플 데이터 / 구매 불가'}
        </p>
      </div>

      <form
        onSubmit={handleFilter}
        className="mb-6 flex flex-wrap items-end gap-3 rounded-card border border-border bg-background p-4 sm:p-5"
      >
        <label className="min-w-40 flex-1 text-sm font-bold">
          상품명 검색
          <input
            id="product-search"
            name="q"
            defaultValue={query}
            maxLength={100}
            className="mt-2 block min-h-12 w-full rounded-button border border-border px-3 font-normal"
            placeholder="상품명 검색"
          />
        </label>
        {productDataSource === 'api' ? (
          <input type="hidden" name="brandId" value={brand} />
        ) : (
          <label className="text-sm font-bold">
            브랜드
            <select
              id="product-brand"
              aria-label="브랜드"
              name="brand"
              defaultValue={brand}
              className="mt-2 block min-h-12 rounded-button border border-border bg-background px-3 font-normal"
            >
              <option value="">전체 브랜드</option>
              {productBrands.map((item) => (
                <option key={item} value={item}>
                  {item}
                </option>
              ))}
              {brand && !productBrands.includes(brand) && (
                <option value={brand}>알 수 없는 브랜드</option>
              )}
            </select>
          </label>
        )}
        <button
          id="product-filter-submit"
          className="min-h-12 rounded-button bg-accent px-6 font-bold text-primary hover:bg-[#c7ed24]"
          type="submit"
        >
          검색 적용
        </button>
        <Link
          to="/products"
          className="min-h-12 px-3 py-3 text-sm font-bold underline underline-offset-4"
        >
          초기화
        </Link>
      </form>

      {productDataSource === 'api' && (
        <ApiBrandFilters
          selectedBrand={brand}
          onBrandChange={handleBrandChange}
        />
      )}

      {error ? (
        <>
          <ErrorState message={error.message} onRetry={retry} />
          {error.status === 401 && (
            <Link
              to="/login"
              state={{
                from:
                  '/products?q=' +
                  encodeURIComponent(query) +
                  (brand ? '&brandId=' + encodeURIComponent(brand) : ''),
              }}
              className="mt-4 inline-block font-bold underline"
            >
              로그인 후 조회
            </Link>
          )}
        </>
      ) : !data ? (
        <Loading />
      ) : (
        <>
          <p role="status" className="mb-5 text-sm text-secondary">
            총 {data.total}개{query ? ' · “' + query + '” 검색 결과' : ''}
          </p>
          {data.items.length ? (
            <div className="product-grid mb-12">
              {data.items.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          ) : (
            <EmptyState>
              검색 결과가 없습니다. 검색어나 브랜드를 변경해 주세요.
            </EmptyState>
          )}
          {data.items.length > 0 && (
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              onPageChange={(next) =>
                setParams({
                  q: query,
                  [productDataSource === 'api' ? 'brandId' : 'brand']: brand,
                  page: String(next),
                })
              }
            />
          )}
          {!data.items.length && data.total > 0 && (
            <button
              className="min-h-11 rounded-button px-4 underline"
              onClick={() => setParams({ q: query, brandId: brand })}
            >
              첫 페이지로
            </button>
          )}
        </>
      )}
    </section>
  );
}

function ApiBrandFilters({ selectedBrand, onBrandChange }) {
  const load = useCallback(() => listAllProducts({ size: 20 }), []);
  const { data, error } = useResource(load);
  const brands = Array.from(
    new Map(
      (data || []).map((product) => [
        product.brandId,
        { id: product.brandId, name: product.brand },
      ]),
    ).values(),
  );

  return (
    <section aria-label="브랜드 필터" className="mb-7">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-sm font-bold">브랜드</h2>
        {error && (
          <span className="text-sm text-danger-text">
            브랜드를 불러오지 못했습니다.
          </span>
        )}
      </div>
      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          aria-pressed={!selectedBrand}
          onClick={() => onBrandChange('')}
          className={
            'min-h-11 rounded-full border px-4 py-2 text-sm font-bold ' +
            (!selectedBrand
              ? 'border-primary bg-primary text-background'
              : 'border-border bg-background hover:bg-surface')
          }
        >
          전체
        </button>
        {brands.map((brand) => (
          <button
            key={brand.id}
            type="button"
            aria-pressed={selectedBrand === brand.id}
            onClick={() => onBrandChange(brand.id)}
            className={
              'min-h-11 rounded-full border px-4 py-2 text-sm font-bold ' +
              (selectedBrand === brand.id
                ? 'border-primary bg-primary text-background'
                : 'border-border bg-background hover:bg-surface')
            }
          >
            {brand.name}
          </button>
        ))}
      </div>
    </section>
  );
}
