import { useCallback } from 'react';
import { Link, useSearchParams } from 'react-router';
import { useSampleCommerce } from '../../hooks/use-sample-commerce.js';
import ProductCard from '../products/ProductCard.jsx';
import { EmptyState, ErrorState, Loading } from '../../components/Feedback.jsx';
import { productDataSource } from '../../api/products-api.js';
import { listMyLikes, listMyReviews } from '../../api/engagement-api.js';
import { useResource } from '../../hooks/use-resource.js';
import Pagination from '../../components/Pagination.jsx';
import ReviewCard from './ReviewCard.jsx';
import { parseProductPage } from '../../utils/product-selection.js';

export default function AccountEngagement() {
  return productDataSource === 'api' ? (
    <ApiAccountEngagement />
  ) : (
    <SampleAccountEngagement />
  );
}

function ApiAccountEngagement() {
  return (
    <>
      <ApiLikes />
      <ApiReviews />
    </>
  );
}

function ApiLikes() {
  const [params, setParams] = useSearchParams();
  const page = parseProductPage(params.get('likesPage'));
  const load = useCallback(() => listMyLikes({ page, size: 20 }), [page]);
  const { data, error, retry } = useResource(load);
  return (
    <section className="mt-12" aria-labelledby="likes-heading">
      <h2 id="likes-heading" className="mb-4 text-xl font-black">
        좋아요 상품
      </h2>
      <p className="mb-5 text-sm leading-relaxed text-secondary">
        공개 중인 상품 중 내가 좋아요한 상품입니다.
      </p>
      {error ? (
        <ErrorState message={error.message} onRetry={retry} />
      ) : !data ? (
        <Loading>좋아요 상품을 불러오는 중입니다.</Loading>
      ) : data.items.length ? (
        <>
          <div className="product-grid">
            {data.items.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={(next) =>
              setParams((current) => {
                current.set('likesPage', String(next));
                return current;
              })
            }
          />
        </>
      ) : (
        <EmptyState>좋아요한 상품이 없습니다.</EmptyState>
      )}
    </section>
  );
}

function ApiReviews() {
  const [params, setParams] = useSearchParams();
  const page = parseProductPage(params.get('reviewsPage'));
  const load = useCallback(() => listMyReviews({ page, size: 20 }), [page]);
  const { data, error, retry } = useResource(load);
  return (
    <section className="mt-12" aria-labelledby="my-reviews-heading">
      <h2 id="my-reviews-heading" className="mb-4 text-xl font-black">
        내 리뷰
      </h2>
      {error ? (
        <ErrorState message={error.message} onRetry={retry} />
      ) : !data ? (
        <Loading>내 리뷰를 불러오는 중입니다.</Loading>
      ) : data.items.length ? (
        <>
          <ul className="divide-y divide-border rounded-card border border-border px-4 sm:px-6">
            {data.items.map((review) => (
              <li key={review.id} className="py-5">
                <Link
                  to={`/products/${review.productId}#reviews`}
                  className="font-bold underline underline-offset-4"
                >
                  {review.productName}
                </Link>
                <div className="mt-4">
                  <ReviewCard review={review} onChanged={retry} />
                </div>
              </li>
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={(next) =>
              setParams((current) => {
                current.set('reviewsPage', String(next));
                return current;
              })
            }
          />
        </>
      ) : (
        <EmptyState>작성한 리뷰가 없습니다.</EmptyState>
      )}
    </section>
  );
}

function SampleAccountEngagement() {
  const { likes, reviews } = useSampleCommerce();
  return (
    <>
      <section className="mt-12" aria-labelledby="sample-likes-heading">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <h2 id="sample-likes-heading" className="text-xl font-black">
            샘플 좋아요 상품
          </h2>
          <span className="rounded-full bg-surface px-3 py-2 text-xs font-bold">
            MOCK
          </span>
        </div>
        <p className="mb-5 text-sm leading-relaxed text-secondary">
          현재 세션에서 선택한 체험 상품이며 로그아웃·새로고침하면 초기화됩니다.
        </p>
        {likes.length ? (
          <div className="product-grid">
            {likes.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        ) : (
          <EmptyState>샘플 좋아요 상품이 없습니다.</EmptyState>
        )}
      </section>
      <section className="mt-12" aria-labelledby="sample-reviews-heading">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <h2 id="sample-reviews-heading" className="text-xl font-black">
            내 샘플 리뷰 목록
          </h2>
          <span className="rounded-full bg-surface px-3 py-2 text-xs font-bold">
            MOCK
          </span>
        </div>
        <p className="mb-5 text-sm leading-relaxed text-secondary">
          공개 리뷰가 아닌 현재 세션의 작성 체험 기록입니다.
        </p>
        {reviews.length ? (
          <ul className="divide-y divide-border rounded-card border border-border px-4 sm:px-6">
            {reviews.map((review) => (
              <li key={review.productId} className="py-5">
                <Link
                  to={'/products/' + review.productId + '#sample-reviews'}
                  className="font-bold underline underline-offset-4"
                >
                  {review.productName}
                </Link>
                <p className="mt-3 text-sm">평점 {review.rating} / 5</p>
                <p className="mt-3 whitespace-pre-wrap break-words text-sm leading-relaxed">
                  {review.content}
                </p>
                <Link
                  to={'/products/' + review.productId + '#sample-reviews'}
                  className="mt-4 inline-flex min-h-11 items-center text-sm font-bold underline"
                >
                  상품에서 리뷰 확인·수정
                </Link>
              </li>
            ))}
          </ul>
        ) : (
          <EmptyState>작성한 샘플 리뷰가 없습니다.</EmptyState>
        )}
      </section>
    </>
  );
}
