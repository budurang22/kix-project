import Button from './Button.jsx';
export function Loading({ children = '불러오는 중입니다.' }) {
  return (
    <p
      role="status"
      className="rounded-card bg-surface px-5 py-12 text-center text-secondary"
    >
      {children}
    </p>
  );
}
export function ErrorState({ message, onRetry }) {
  return (
    <div
      role="alert"
      className="space-y-4 rounded-card border border-danger/30 bg-red-50 px-5 py-6"
    >
      <p className="text-danger-text">{message}</p>
      {onRetry && <Button onClick={onRetry}>다시 시도</Button>}
    </div>
  );
}
export function EmptyState({ children = '표시할 정보가 없습니다.' }) {
  return (
    <p
      role="status"
      className="rounded-card bg-surface p-8 text-center text-secondary"
    >
      {children}
    </p>
  );
}
