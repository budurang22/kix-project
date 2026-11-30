import { useCallback, useEffect, useId, useRef, useState } from 'react';
import { useNavigate, useLocation } from 'react-router';
import { useAuth } from '../../hooks/use-auth.js';
import { useSampleCommerce } from '../../hooks/use-sample-commerce.js';
import { usePendingAction } from '../../hooks/use-pending-action.js';
import { useResource } from '../../hooks/use-resource.js';
import { listProductReviews } from '../../api/engagement-api.js';
import { EmptyState, ErrorState, Loading } from '../../components/Feedback.jsx';
import Pagination from '../../components/Pagination.jsx';
import Button from '../../components/Button.jsx';
import ReviewEditor from './ReviewEditor.jsx';
import ReviewCard from './ReviewCard.jsx';
export default function ProductReviews({ product }) {
  return product.source === 'api' ? (
    <ApiProductReviews product={product} />
  ) : (
    <SampleProductReviews product={product} />
  );
}

function SampleProductReviews({ product }) {
  const { session } = useAuth();
  const section = useRef(null);
  useEffect(() => {
    if (window.location.hash === '#sample-reviews') {
      section.current?.focus({ preventScroll: true });
      section.current?.scrollIntoView();
    }
  }, [product.id]);
  const { orders, reviews, saveReview } = useSampleCommerce();
  const [isEditing, setIsEditing] = useState(false);
  const review = reviews.find((item) => item.productId === product.id);
  const hasPurchased = orders.some((order) => order.productId === product.id);
  return (
    <section
      ref={section}
      id="sample-reviews"
      tabIndex={-1}
      className="mt-12 border-t border-border pt-8"
    >
      <h2 className="text-xl font-bold">내 샘플 리뷰</h2>
      <p className="my-4 text-sm leading-relaxed text-secondary">
        MOCK · 현재 로그인 세션의 리뷰 체험입니다. 공개 리뷰가 아니며 서버에
        저장되지 않습니다. 로그아웃·새로고침하면 초기화됩니다.
      </p>
      {!session ? (
        <p className="text-sm">
          로그인하고 샘플 주문을 완료하면 리뷰를 체험할 수 있습니다.
        </p>
      ) : !hasPurchased ? (
        <p className="text-sm">
          현재 세션에서 이 상품의 샘플 주문을 먼저 완료해 주세요.
        </p>
      ) : review && !isEditing ? (
        <article className="rounded-card bg-surface p-5">
          <p className="font-bold">평점 {review.rating} / 5</p>
          <p className="mt-4 whitespace-pre-wrap break-words leading-relaxed">
            {review.content}
          </p>
          <Button
            variant="secondary"
            className="mt-5"
            onClick={() => setIsEditing(true)}
          >
            샘플 리뷰 수정
          </Button>
        </article>
      ) : (
        <ReviewForm
          key={review ? 'edit' : 'create'}
          review={review}
          productId={product.id}
          saveReview={saveReview}
          onSaved={() => setIsEditing(false)}
          onCancel={review ? () => setIsEditing(false) : null}
        />
      )}
    </section>
  );
}

function ApiProductReviews({ product }) {
  const { session } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [page, setPage] = useState(0);
  const [editingReview, setEditingReview] = useState(null);
  const load = useCallback(
    () => listProductReviews(product.id, { page, size: 20 }),
    [product.id, page],
  );
  const { data, error, retry } = useResource(load);
  const ownReview = data?.items.find((review) => review.mine) || null;
  const section = useRef(null);

  useEffect(() => {
    if (window.location.hash === '#reviews') {
      section.current?.focus({ preventScroll: true });
      section.current?.scrollIntoView();
    }
  }, [product.id]);

  function handleWriteReview() {
    if (!session) {
      navigate('/login', {
        state: { from: location.pathname + location.search + '#reviews' },
      });
      return;
    }
    setEditingReview(ownReview || { id: null, rating: 5, content: '' });
  }

  return (
    <section
      ref={section}
      id="reviews"
      tabIndex={-1}
      className="mt-12 border-t border-border pt-8"
    >
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold">상품 리뷰</h2>
          {data && (
            <p className="mt-1 text-sm text-secondary">{data.total}개</p>
          )}
        </div>
        {session && (
          <Button variant="secondary" onClick={handleWriteReview}>
            {ownReview ? '내 리뷰 수정' : '리뷰 작성'}
          </Button>
        )}
      </div>
      <p className="mb-5 text-sm leading-relaxed text-secondary">
        리뷰 작성은 해당 상품의 주문 이력이 필요하며 서버에서 확인합니다.
      </p>
      {editingReview && (
        <ReviewEditor
          key={editingReview.id || 'new'}
          productId={product.id}
          review={editingReview.id ? editingReview : null}
          onCancel={() => setEditingReview(null)}
          onSaved={() => {
            setEditingReview(null);
            retry();
          }}
        />
      )}
      {error ? (
        <div className="mt-5">
          <ErrorState message={error.message} onRetry={retry} />
        </div>
      ) : !data ? (
        <div className="mt-5">
          <Loading>리뷰를 불러오는 중입니다.</Loading>
        </div>
      ) : data.items.length ? (
        <>
          <ul className="mt-5 divide-y divide-border rounded-card border border-border px-4 sm:px-6">
            {data.items.map((review) => (
              <li key={review.id} className="py-5">
                <ReviewCard review={review} onChanged={retry} showComments />
              </li>
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={setPage}
          />
        </>
      ) : (
        <div className="mt-5">
          <EmptyState>아직 등록된 리뷰가 없습니다.</EmptyState>
        </div>
      )}
    </section>
  );
}

function ReviewForm({ review, productId, saveReview, onSaved, onCancel }) {
  const id = useId();
  const { run, isPending, error } = usePendingAction();
  async function handleSubmit(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const saved = await run(() =>
      saveReview(
        {
          productId,
          rating: Number(fields.get('rating')),
          content: fields.get('content'),
        },
        { isEditing: !!review },
      ),
    );
    if (saved) onSaved();
  }
  return (
    <form
      onSubmit={handleSubmit}
      className="space-y-4"
      aria-label={review ? '샘플 리뷰 수정 양식' : '샘플 리뷰 작성 양식'}
      aria-busy={isPending}
    >
      <div>
        <label
          htmlFor={`${id}-rating`}
          className="mb-2 block text-sm font-bold"
        >
          평점
        </label>
        <select
          id={`${id}-rating`}
          name="rating"
          defaultValue={review?.rating || 5}
          disabled={isPending}
          className="min-h-12 rounded-button border border-border bg-background px-3"
        >
          {[5, 4, 3, 2, 1].map((value) => (
            <option key={value} value={value}>
              {value}점
            </option>
          ))}
        </select>
      </div>
      <div>
        <label
          htmlFor={`${id}-content`}
          className="mb-2 block text-sm font-bold"
        >
          리뷰 내용
        </label>
        <textarea
          id={`${id}-content`}
          name="content"
          required
          maxLength={1000}
          defaultValue={review?.content || ''}
          disabled={isPending}
          aria-describedby={`${id}-help`}
          className="min-h-32 w-full resize-y rounded-button border border-border bg-background p-3"
        />
        <p id={`${id}-help`} className="mt-2 text-xs text-secondary">
          앞뒤 공백 제외 1~1000자 · 개인정보를 입력하지 마세요.
        </p>
      </div>
      {error && (
        <p role="alert" className="text-sm text-danger-text">
          {error}
        </p>
      )}
      <div className="flex flex-wrap gap-3">
        <Button type="submit" disabled={isPending}>
          {isPending
            ? '저장 중…'
            : review
              ? '샘플 리뷰 수정 저장'
              : '샘플 리뷰 등록'}
        </Button>
        {onCancel && (
          <Button variant="secondary" onClick={onCancel} disabled={isPending}>
            수정 취소
          </Button>
        )}
      </div>
    </form>
  );
}
