import { useCallback, useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router';
import { useSampleAdmin } from '../hooks/use-sample-admin.js';
import { useResource } from '../hooks/use-resource.js';
import { usePendingAction } from '../hooks/use-pending-action.js';
import { parseProductPage } from '../utils/product-selection.js';
import { Loading, EmptyState, ErrorState } from '../components/Feedback.jsx';
import Pagination from '../components/Pagination.jsx';
import Modal from '../components/Modal.jsx';
import Button from '../components/Button.jsx';
import { adminDataSource } from '../api/admin-service.js';

export default function AdminProductsPage() {
  const [params] = useSearchParams();
  const query = params.get('q') || '';
  const status = params.get('status') || '';
  const page = parseProductPage(params.get('page'));
  return (
    <AdminResults
      key={JSON.stringify([query, status, page])}
      query={query}
      status={status}
      page={page}
    />
  );
}

function AdminResults({ query, status, page }) {
  const service = useSampleAdmin();
  const location = useLocation();
  const [, setParams] = useSearchParams();
  const load = useCallback(
    () => service.list({ query, status, page }),
    [service, query, status, page],
  );
  const { data, error, retry } = useResource(load);
  const [selected, setSelected] = useState(null);
  const [message, setMessage] = useState(location.state?.message || '');
  const { run, isPending, error: deleteError } = usePendingAction();

  function handleFilter(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    setParams({ q: values.get('q').trim(), status: values.get('status') });
  }

  async function handleDelete() {
    const result = await run(() => service.remove(selected.id));
    if (result) {
      setSelected(null);
      setMessage(
        adminDataSource === 'api'
          ? '상품을 논리 삭제했습니다.'
          : '샘플 상품을 논리 삭제했습니다.',
      );
      retry();
    }
  }

  return (
    <section aria-labelledby="admin-products-heading">
      <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-bold tracking-[0.15em] text-secondary">
            {adminDataSource === 'api'
              ? 'PRODUCT MANAGEMENT · API'
              : 'PRODUCT MANAGEMENT · MOCK'}
          </p>
          <h1 id="admin-products-heading" className="mt-2 text-3xl font-black">
            관리자 상품
          </h1>
        </div>
        <Link
          to="/admin/products/new"
          className="inline-flex min-h-11 items-center rounded-button bg-accent px-5 py-3 font-bold"
        >
          {adminDataSource === 'api' ? '상품 등록' : '샘플 상품 등록'}
        </Link>
      </div>
      <form
        onSubmit={handleFilter}
        className="mb-6 flex flex-wrap items-end gap-3 rounded-card border border-border p-4 sm:p-5"
      >
        <label className="min-w-40 flex-1 text-sm font-bold">
          관리자 상품 검색
          <input
            name="q"
            defaultValue={query}
            maxLength={255}
            className="mt-2 block min-h-12 w-full rounded-button border border-border px-3 font-normal"
          />
        </label>
        <label className="text-sm font-bold">
          판매 상태
          <select
            aria-label="판매 상태 필터"
            name="status"
            defaultValue={status}
            className="mt-2 block min-h-12 rounded-button border border-border bg-background px-3 font-normal"
          >
            <option value="">전체</option>
            <option value="ON_SALE">판매 중</option>
            <option value="STOPPED">판매 중지</option>
            {status && !['ON_SALE', 'STOPPED'].includes(status) && (
              <option value={status}>알 수 없는 상태</option>
            )}
          </select>
        </label>
        <Button type="submit">필터 적용</Button>
        <Link
          to="/admin"
          className="min-h-12 px-3 py-3 text-sm font-bold underline"
        >
          초기화
        </Link>
      </form>
      {message && (
        <p
          role="status"
          className="my-4 rounded-button bg-accent/35 px-4 py-3 text-sm font-bold"
        >
          {message}
        </p>
      )}
      {error ? (
        <ErrorState message={error.message} onRetry={retry} />
      ) : !data ? (
        <Loading />
      ) : (
        <>
          <p role="status" className="mb-4 text-sm text-secondary">
            {adminDataSource === 'api' ? '상품' : '샘플 상품'} {data.total}개
          </p>
          {!data.items.length ? (
            <EmptyState>
              조건에 맞는 {adminDataSource === 'api' ? '상품' : '샘플 상품'}이
              없습니다.
            </EmptyState>
          ) : (
            <ul className="mb-8 divide-y divide-border rounded-card border border-border px-4 sm:px-6">
              {data.items.map((product) => (
                <li
                  key={product.id}
                  className="flex flex-wrap items-center justify-between gap-4 py-5"
                >
                  <div className="min-w-0 flex-1">
                    <p className="text-xs font-bold text-secondary">
                      {product.brand} ·{' '}
                      {product.status === 'ON_SALE' ? '판매 중' : '판매 중지'}
                    </p>
                    <h2 className="mt-2 break-words font-bold">
                      {product.name}
                    </h2>
                    <p className="mt-2 text-sm text-secondary">
                      {product.price.toLocaleString('ko-KR')}원 · 옵션{' '}
                      {product.optionCount ?? product.options.length}개 · 총
                      재고{' '}
                      {product.totalStock ??
                        product.options.reduce(
                          (total, option) => total + option.stock,
                          0,
                        )}
                      개
                    </p>
                  </div>
                  <div className="flex gap-2">
                    <Link
                      to={'/admin/products/' + product.id + '/edit'}
                      aria-label={product.name + ' 수정'}
                      className="inline-flex min-h-11 items-center rounded-button border border-primary px-4 py-3 text-sm font-bold"
                    >
                      수정
                    </Link>
                    <Button
                      variant="secondary"
                      aria-label={product.name + ' 삭제'}
                      onClick={() => setSelected(product)}
                    >
                      삭제
                    </Button>
                  </div>
                </li>
              ))}
            </ul>
          )}
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={(next) =>
              setParams({ q: query, status, page: String(next) })
            }
          />
        </>
      )}
      <Modal
        isOpen={!!selected}
        title={
          adminDataSource === 'api' ? '상품 삭제 확인' : '샘플 상품 삭제 확인'
        }
        onClose={() => {
          if (!isPending) setSelected(null);
        }}
      >
        <p className="break-words font-bold">{selected?.name}</p>
        <p className="mt-4 text-sm text-secondary">
          {adminDataSource === 'api'
            ? '상품을 논리 삭제합니다. 상품과 옵션 행 및 주문 이력은 보존되며 공개 상품 목록에서는 제외됩니다.'
            : '관리자 샘플 목록에서 논리 삭제합니다. 사용자용 샘플·서버 데이터는 변경하지 않습니다.'}
        </p>
        {deleteError && (
          <p role="alert" className="mt-4 text-danger-text">
            {deleteError}
          </p>
        )}
        <Button className="mt-6" disabled={isPending} onClick={handleDelete}>
          {isPending
            ? '처리 중…'
            : adminDataSource === 'api'
              ? '상품 삭제 확인'
              : '샘플 삭제 확인'}
        </Button>
      </Modal>
    </section>
  );
}
