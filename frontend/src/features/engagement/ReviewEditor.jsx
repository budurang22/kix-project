import { useId } from 'react';
import {
  createProductReview,
  updateProductReview,
} from '../../api/engagement-api.js';
import { usePendingAction } from '../../hooks/use-pending-action.js';
import Button from '../../components/Button.jsx';

export default function ReviewEditor({ productId, review, onCancel, onSaved }) {
  const id = useId();
  const { run, isPending, error } = usePendingAction();

  async function handleSubmit(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const input = {
      rating: Number(fields.get('rating')),
      content: String(fields.get('content') || '').trim(),
    };
    const saved = await run(() => {
      if (!input.content) throw new Error('리뷰 내용을 입력해 주세요.');
      return review
        ? updateProductReview(review.id, input)
        : createProductReview(productId, input);
    });
    if (saved) onSaved();
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="mb-6 space-y-4 rounded-card border border-border p-5"
      aria-busy={isPending}
    >
      <h3 className="font-bold">{review ? '내 리뷰 수정' : '리뷰 작성'}</h3>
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
          {[5, 4, 3, 2, 1].map((rating) => (
            <option key={rating} value={rating}>
              {rating}점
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
          className="min-h-32 w-full rounded-button border border-border bg-background p-3"
        />
        <p className="mt-1 text-xs text-secondary">최대 1,000자</p>
      </div>
      {error && (
        <p role="alert" className="text-sm text-danger-text">
          {error}
        </p>
      )}
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={isPending}>
          {isPending ? '저장 중…' : '서버에 리뷰 저장'}
        </Button>
        <Button
          type="button"
          variant="secondary"
          disabled={isPending}
          onClick={onCancel}
        >
          취소
        </Button>
      </div>
    </form>
  );
}
