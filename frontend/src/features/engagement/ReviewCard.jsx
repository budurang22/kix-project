import { useState } from 'react';
import { deleteProductReview } from '../../api/engagement-api.js';
import { usePendingAction } from '../../hooks/use-pending-action.js';
import Button from '../../components/Button.jsx';
import Modal from '../../components/Modal.jsx';
import ReviewEditor from './ReviewEditor.jsx';
import ReviewComments from './ReviewComments.jsx';

export default function ReviewCard({
  review,
  onChanged,
  showComments = false,
}) {
  const [editing, setEditing] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const { run, isPending, error } = usePendingAction();
  async function handleDelete() {
    if (await run(() => deleteProductReview(review.id))) {
      setConfirmDelete(false);
      onChanged();
    }
  }
  return (
    <article aria-label={`${review.nickname}의 리뷰`}>
      <div className="flex flex-wrap items-center gap-3 text-sm">
        <span className="font-bold">{review.nickname}</span>
        <span>평점 {review.rating} / 5</span>
        {review.mine && (
          <span className="rounded-full bg-accent px-2 py-1 text-xs font-bold">
            내 리뷰
          </span>
        )}
      </div>
      <p className="mt-3 whitespace-pre-wrap break-words text-sm leading-relaxed">
        {review.content}
      </p>
      <time
        className="mt-3 block text-xs text-secondary"
        dateTime={review.updatedAt}
      >
        작성 {review.createdAt.slice(0, 10)}
        {review.updatedAt !== review.createdAt ? ' · 수정됨' : ''}
      </time>
      {review.mine && (
        <div className="my-3 flex flex-wrap gap-2">
          <Button
            variant="secondary"
            disabled={isPending || editing}
            onClick={() => setEditing(true)}
          >
            리뷰 수정
          </Button>
          <Button
            variant="secondary"
            disabled={isPending || editing}
            onClick={() => setConfirmDelete(true)}
          >
            리뷰 삭제
          </Button>
        </div>
      )}
      {editing && (
        <ReviewEditor
          review={review}
          productId={review.productId}
          onCancel={() => setEditing(false)}
          onSaved={() => {
            setEditing(false);
            onChanged();
          }}
        />
      )}
      {showComments && <ReviewComments reviewId={review.id} />}
      <Modal
        isOpen={confirmDelete}
        title="리뷰 삭제 확인"
        onClose={() => {
          if (!isPending) setConfirmDelete(false);
        }}
      >
        <p className="text-sm leading-relaxed">
          리뷰와 연결된 댓글이 함께 삭제됩니다. 삭제하시겠어요?
        </p>
        {error && (
          <p role="alert" className="mt-3 text-sm text-danger-text">
            {error}
          </p>
        )}
        <Button className="mt-4" disabled={isPending} onClick={handleDelete}>
          {isPending ? '삭제 중…' : '리뷰 삭제 확인'}
        </Button>
      </Modal>
    </article>
  );
}
