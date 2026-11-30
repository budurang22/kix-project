import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { useAuth } from '../../hooks/use-auth.js';
import { useSampleCommerce } from '../../hooks/use-sample-commerce.js';
import { usePendingAction } from '../../hooks/use-pending-action.js';
import { setProductLiked } from '../../api/engagement-api.js';

export default function LikeButton({ product }) {
  const { session } = useAuth();
  const { likes, setLiked } = useSampleCommerce();
  const [apiLiked, setApiLiked] = useState(product.liked ?? false);
  const [apiLikeCount, setApiLikeCount] = useState(product.likeCount);
  const { run, isPending, error } = usePendingAction();
  const navigate = useNavigate();
  const location = useLocation();
  const isSample = product.source !== 'api';
  const isLiked = isSample
    ? likes.some((item) => item.id === product.id)
    : apiLiked;

  function handleLike() {
    if (!session) {
      navigate('/login', {
        state: { from: location.pathname + location.search },
      });
      return;
    }
    if (isSample) {
      run(() => setLiked(product.id, !isLiked));
      return;
    }
    run(async () => {
      await setProductLiked(product.id, !isLiked);
      setApiLiked(!isLiked);
      if (typeof apiLikeCount === 'number')
        setApiLikeCount((count) => Math.max(0, count + (isLiked ? -1 : 1)));
      return true;
    });
  }

  return (
    <div className="mt-4">
      <button
        type="button"
        onClick={handleLike}
        disabled={isPending}
        aria-pressed={isLiked}
        aria-label={
          (isSample
            ? isLiked
              ? '샘플 좋아요 취소: '
              : '샘플 좋아요: '
            : isLiked
              ? '좋아요 취소: '
              : '좋아요: ') + product.name
        }
        className={
          'min-h-11 w-full rounded-button border px-3 py-2 text-sm font-bold disabled:opacity-45 ' +
          (isLiked
            ? 'border-primary bg-accent text-primary'
            : 'border-border bg-background hover:bg-surface')
        }
      >
        <span aria-hidden="true">{isLiked ? '♥' : '♡'}</span>{' '}
        {isPending
          ? '처리 중…'
          : isSample
            ? '샘플 좋아요'
            : `좋아요${typeof apiLikeCount === 'number' ? ` · ${apiLikeCount}` : ''}`}
      </button>
      {error && (
        <p role="alert" className="mt-2 text-sm text-danger-text">
          {error}
        </p>
      )}
    </div>
  );
}
