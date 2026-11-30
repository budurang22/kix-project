import { useCallback } from 'react';
import AccountEngagement from '../features/engagement/AccountEngagement.jsx';
import { Link, useSearchParams } from 'react-router';
import { listMyOrders } from '../api/orders-api.js';
import { productDataSource } from '../api/products-api.js';
import { useAuth } from '../hooks/use-auth.js';
import { useSampleCommerce } from '../hooks/use-sample-commerce.js';
import { useResource } from '../hooks/use-resource.js';
import { EmptyState, ErrorState, Loading } from '../components/Feedback.jsx';
import Pagination from '../components/Pagination.jsx';

export default function AccountPage() {
  const { session } = useAuth();
  const { orders } = useSampleCommerce();

  return (
    <div className="mx-auto max-w-5xl">
      <p className="text-xs font-bold tracking-[0.18em] text-secondary">
        MY KIX
      </p>
      <h1 className="mb-8 mt-2 text-3xl font-black sm:text-4xl">마이페이지</h1>
      <section className="rounded-card border border-border p-5 sm:p-7">
        <h2 className="mb-5 text-lg font-black">회원 정보</h2>
        <dl className="grid gap-4 text-sm sm:grid-cols-2">
          <div className="rounded-button bg-surface p-4">
            <dt className="text-secondary">회원 번호</dt>
            <dd className="mt-2 break-all font-bold">{session.member.id}</dd>
          </div>
          <div className="rounded-button bg-surface p-4">
            <dt className="text-secondary">권한</dt>
            <dd className="mt-2 font-bold">{session.member.role}</dd>
          </div>
        </dl>
      </section>

      <OrderHistory sampleOrders={orders} />

      <AccountEngagement />
      {productDataSource !== 'api' && (
        <p className="mt-10 border-t border-border pt-5 text-sm text-secondary">
          좋아요·리뷰는 현재 로그인 세션의 샘플 체험이며 서버에 저장되지
          않습니다.
        </p>
      )}
    </div>
  );
}

function OrderHistory({ sampleOrders }) {
  return productDataSource === 'api' ? (
    <ApiOrderHistory />
  ) : (
    <SampleOrderHistory orders={sampleOrders} />
  );
}

function OrderHeading({ isSample }) {
  return (
    <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
      <div>
        <p className="text-xs font-bold tracking-[0.15em] text-secondary">
          ORDER HISTORY
        </p>
        <h2 id="orders-heading" className="mt-2 text-xl font-black">
          {isSample ? '샘플 주문 내역' : '주문 내역'}
        </h2>
      </div>
      <p className="rounded-full bg-surface px-3 py-2 text-xs font-bold">
        {isSample ? 'MOCK' : '실제 주문 API'}
      </p>
    </div>
  );
}

function ApiOrderHistory() {
  const [params, setParams] = useSearchParams();
  const rawPage = Number(params.get('page') || 0);
  const page = Number.isSafeInteger(rawPage) && rawPage >= 0 ? rawPage : 0;
  const load = useCallback(() => listMyOrders({ page, size: 20 }), [page]);
  const { data, error, retry } = useResource(load);

  return (
    <section className="mt-10" aria-labelledby="orders-heading">
      <OrderHeading isSample={false} />
      <p className="mb-4 text-sm leading-relaxed text-secondary">
        로그인한 회원의 서버 주문 내역입니다. 실제 결제·배송은 제공하지
        않습니다.
      </p>
      {error ? (
        <ErrorState message={error.message} onRetry={retry} />
      ) : !data ? (
        <Loading>주문 내역을 불러오는 중입니다.</Loading>
      ) : data.items.length ? (
        <>
          <ul className="mb-6 divide-y divide-border rounded-card border border-border px-4 sm:px-6">
            {data.items.map((order) => (
              <li key={order.id}>
                <Link
                  to={'/orders/' + order.id}
                  className="flex min-h-20 flex-wrap items-center justify-between gap-4 py-5"
                >
                  <div className="min-w-0">
                    <p className="break-all text-xs text-secondary">
                      {order.orderNumber}
                    </p>
                    <h3 className="mt-2 break-words font-bold">
                      {order.productName}
                    </h3>
                    <p className="mt-2 text-sm text-secondary">
                      {order.sizeMm} mm · {order.quantity}개 · {order.status}
                    </p>
                  </div>
                  <span className="font-bold">
                    {order.totalPrice.toLocaleString('ko-KR')}원{' '}
                    <span aria-hidden="true">→</span>
                  </span>
                </Link>
              </li>
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onPageChange={(next) => setParams({ page: String(next) })}
          />
        </>
      ) : (
        <EmptyState>주문 내역이 없습니다.</EmptyState>
      )}
    </section>
  );
}

function SampleOrderHistory({ orders }) {
  return (
    <section className="mt-10" aria-labelledby="orders-heading">
      <OrderHeading isSample />
      <p className="mb-4 text-sm leading-relaxed text-secondary">
        아래는 현재 로그인 세션의 샘플 체험 내역이며 로그아웃·새로고침 시
        초기화됩니다.
      </p>
      {orders.length ? (
        <ul className="divide-y divide-border rounded-card border border-border px-4 sm:px-6">
          {orders.map((order) => (
            <li key={order.id}>
              <Link
                to={'/orders/sample/' + order.id}
                className="flex min-h-20 flex-wrap items-center justify-between gap-4 py-5"
              >
                <div className="min-w-0">
                  <p className="text-xs text-secondary">{order.id}</p>
                  <h3 className="mt-2 break-words font-bold">
                    {order.productName}
                  </h3>
                  <p className="mt-2 text-sm text-secondary">
                    {order.sizeMm} mm · {order.quantity}개
                  </p>
                </div>
                <span className="font-bold">
                  {order.totalPrice.toLocaleString('ko-KR')}원{' '}
                  <span aria-hidden="true">→</span>
                </span>
              </Link>
            </li>
          ))}
        </ul>
      ) : (
        <EmptyState>샘플 주문 내역이 없습니다.</EmptyState>
      )}
      <Link
        to="/products"
        className="mt-4 inline-flex min-h-11 items-center py-3 font-bold underline"
      >
        상품 탐색
      </Link>
    </section>
  );
}
