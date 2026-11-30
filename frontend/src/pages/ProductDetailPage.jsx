import { useCallback } from 'react';
import { Link, useParams } from 'react-router';
import { useSampleCommerce } from '../hooks/use-sample-commerce.js';
import { getProduct } from '../api/products-api.js';
import { useResource } from '../hooks/use-resource.js';
import { Loading, ErrorState } from '../components/Feedback.jsx';
import ProductImage from '../features/products/ProductImage.jsx';
import LikeButton from '../features/engagement/LikeButton.jsx';
import ProductReviews from '../features/engagement/ProductReviews.jsx';
import ProductOptions from '../features/products/ProductOptions.jsx';

export default function ProductDetailPage() {
  const { id } = useParams();
  return <ProductDetail key={id} id={id} />;
}

function ProductDetail({ id }) {
  const load = useCallback(() => getProduct(id), [id]);
  const { data, error, retry } = useResource(load);
  const { applyInventory } = useSampleCommerce();
  const product = data ? applyInventory(data) : null;

  if (error) {
    return (
      <section className="mx-auto max-w-5xl space-y-5 py-4">
        <ErrorState
          message={error.message}
          onRetry={
            error.status === 404 || error.code === 'INVALID_PRODUCT_ID'
              ? undefined
              : retry
          }
        />
        <Link to="/products" className="font-bold underline underline-offset-4">
          상품 목록으로
        </Link>
      </section>
    );
  }
  if (!product) return <Loading>상품 정보를 불러오는 중입니다.</Loading>;

  return (
    <div className="mx-auto max-w-6xl">
      <nav aria-label="현재 위치" className="mb-6 text-sm text-secondary">
        <Link to="/products" className="font-bold underline underline-offset-4">
          상품 탐색
        </Link>
        <span aria-hidden="true" className="mx-2">
          /
        </span>
        <span>{product.brand}</span>
      </nav>
      <p className="mb-5 inline-flex rounded-full bg-surface px-3 py-2 text-xs font-bold text-secondary">
        {product.source === 'api'
          ? '실제 상품 정보 · AI 생성 데모 이미지'
          : 'MOCK · 상품 정보와 재고는 샘플입니다'}
      </p>
      <div className="grid items-start gap-8 lg:grid-cols-2 lg:gap-12">
        <ProductImage
          name={product.name}
          imageUrl={product.imageUrl}
          priority
          className="lg:sticky lg:top-8"
        />
        <section className="rounded-card border border-border bg-background p-5 sm:p-8">
          <p className="text-xs font-bold tracking-[0.15em] text-secondary">
            {product.brand}
          </p>
          <h1 className="mt-3 text-3xl font-black tracking-tight sm:text-4xl">
            {product.name}
          </h1>
          <p className="mt-5 text-2xl font-black">
            {product.price.toLocaleString('ko-KR')}원
          </p>
          <p className="mt-5 leading-relaxed text-secondary">
            {product.description}
          </p>
          {product.source !== 'api' && <LikeButton product={product} />}
          <ProductOptions product={product} />
          {product.source === 'api' ? (
            <section className="mt-10 border-t border-border pt-6">
              <h2 className="font-bold">상품 리뷰</h2>
              <p className="mt-2 text-sm leading-relaxed text-secondary">
                리뷰 기능은 API 준비 후 제공됩니다.
              </p>
            </section>
          ) : (
            <ProductReviews product={product} />
          )}
        </section>
      </div>
    </div>
  );
}
