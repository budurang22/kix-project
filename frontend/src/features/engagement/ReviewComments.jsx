import { useCallback, useId, useState } from 'react';
import { Link, useLocation } from 'react-router';
import { useAuth } from '../../hooks/use-auth.js';
import { useResource } from '../../hooks/use-resource.js';
import { usePendingAction } from '../../hooks/use-pending-action.js';
import {
  createReviewComment,
  listReviewComments,
  updateReviewComment,
  deleteReviewComment,
} from '../../api/engagement-api.js';
import Button from '../../components/Button.jsx';
import Modal from '../../components/Modal.jsx';
import Pagination from '../../components/Pagination.jsx';
import { EmptyState, ErrorState, Loading } from '../../components/Feedback.jsx';

export default function ReviewComments({ reviewId }) {
  const [expanded, setExpanded] = useState(false);
  const id = useId();
  return (
    <div className="mt-4 border-t border-border pt-3">
      <button
        type="button"
        className="min-h-11 text-sm font-bold underline underline-offset-4"
        aria-expanded={expanded}
        aria-controls={id}
        onClick={() => setExpanded(!expanded)}
      >
        {expanded ? '댓글 닫기' : '댓글 보기'}
      </button>
      {expanded && (
        <div id={id}>
          <CommentList reviewId={reviewId} />
        </div>
      )}
    </div>
  );
}

function CommentList({ reviewId }) {
  const { session } = useAuth();
  const location = useLocation();
  const [page, setPage] = useState(0);
  const load = useCallback(
    () => listReviewComments(reviewId, { page }),
    [reviewId, page],
  );
  const { data, error, retry } = useResource(load);
  return (
    <section
      aria-label="리뷰 댓글"
      className="mt-2 rounded-card bg-surface p-4"
    >
      {error ? (
        <ErrorState message={error.message} onRetry={retry} />
      ) : !data ? (
        <Loading>댓글을 불러오는 중입니다.</Loading>
      ) : (
        <>
          <p className="mb-3 text-xs text-secondary">
            댓글 {data.total}개 · 오래된 순
          </p>
          {data.items.length ? (
            <ul className="divide-y divide-border">
              {data.items.map((comment) => (
                <li className="py-4" key={comment.id}>
                  <CommentItem comment={comment} onChanged={retry} />
                </li>
              ))}
            </ul>
          ) : (
            <EmptyState>아직 댓글이 없습니다.</EmptyState>
          )}
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={setPage}
          />
        </>
      )}
      {session ? (
        <CommentForm
          onSave={(content) => createReviewComment(reviewId, content)}
          onSaved={retry}
        />
      ) : (
        <p className="mt-4 text-sm">
          <Link
            className="font-bold underline"
            to="/login"
            state={{ from: location.pathname + '#reviews' }}
          >
            로그인
          </Link>{' '}
          후 댓글을 작성할 수 있습니다.
        </p>
      )}
    </section>
  );
}

function CommentItem({ comment, onChanged }) {
  const [editing, setEditing] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const { run, isPending, error } = usePendingAction();
  async function handleDelete() {
    if (await run(() => deleteReviewComment(comment.id))) {
      setConfirmDelete(false);
      onChanged();
    }
  }
  return (
    <article aria-label={`${comment.nickname}의 댓글`}>
      <p className="text-sm font-bold">
        {comment.nickname}
        {comment.mine ? ' · 내 댓글' : ''}
      </p>
      <p className="mt-2 whitespace-pre-wrap break-words text-sm leading-relaxed">
        {comment.content}
      </p>
      <time
        dateTime={comment.createdAt}
        className="mt-2 block text-xs text-secondary"
      >
        {comment.createdAt.slice(0, 10)}
      </time>
      {comment.mine && (
        <div className="mt-2 flex gap-3">
          <Button
            variant="secondary"
            disabled={editing || isPending}
            onClick={() => setEditing(true)}
          >
            댓글 수정
          </Button>
          <Button
            variant="secondary"
            disabled={editing || isPending}
            onClick={() => setConfirmDelete(true)}
          >
            댓글 삭제
          </Button>
        </div>
      )}
      {editing && (
        <CommentForm
          comment={comment}
          onSave={(content) => updateReviewComment(comment.id, content)}
          onSaved={() => {
            setEditing(false);
            onChanged();
          }}
          onCancel={() => setEditing(false)}
        />
      )}
      <Modal
        isOpen={confirmDelete}
        title="댓글 삭제 확인"
        onClose={() => {
          if (!isPending) setConfirmDelete(false);
        }}
      >
        <p className="text-sm">이 댓글을 삭제하시겠어요?</p>
        {error && (
          <p role="alert" className="mt-3 text-sm text-danger-text">
            {error}
          </p>
        )}
        <Button className="mt-4" disabled={isPending} onClick={handleDelete}>
          {isPending ? '삭제 중…' : '댓글 삭제 확인'}
        </Button>
      </Modal>
    </article>
  );
}

function CommentForm({ comment, onSave, onSaved, onCancel }) {
  const id = useId();
  const [content, setContent] = useState(comment?.content || '');
  const { run, isPending, error } = usePendingAction();
  async function submit(event) {
    event.preventDefault();
    const result = await run(() => {
      if (!content.trim()) throw new Error('댓글 내용을 입력해 주세요.');
      return onSave(content.trim());
    });
    if (result) {
      setContent('');
      onSaved();
    }
  }
  return (
    <form
      onSubmit={submit}
      className="mt-4 space-y-3"
      aria-label={comment ? '댓글 수정 양식' : '댓글 작성 양식'}
      aria-busy={isPending}
    >
      <label htmlFor={id} className="block text-sm font-bold">
        {comment ? '수정할 댓글' : '댓글 내용'}
      </label>
      <textarea
        id={id}
        required
        maxLength={500}
        value={content}
        onChange={(event) => setContent(event.target.value)}
        disabled={isPending}
        className="min-h-24 w-full rounded-button border border-border bg-background p-3 text-sm"
      />
      <p className="text-xs text-secondary">최대 500자</p>
      {error && (
        <p role="alert" className="text-sm text-danger-text">
          {error}
        </p>
      )}
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={isPending}>
          {isPending ? '저장 중…' : comment ? '댓글 수정 저장' : '댓글 등록'}
        </Button>
        {onCancel && (
          <Button variant="secondary" disabled={isPending} onClick={onCancel}>
            수정 취소
          </Button>
        )}
      </div>
    </form>
  );
}
