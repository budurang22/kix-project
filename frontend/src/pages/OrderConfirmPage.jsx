import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { useSampleCommerce } from '../hooks/use-sample-commerce.js';
import OrderSummary from '../features/orders/OrderSummary.jsx';
import Button from '../components/Button.jsx';
import { EmptyState } from '../components/Feedback.jsx';
import ProductImage from '../features/products/ProductImage.jsx';

export default function OrderConfirmPage() {
  const { draft, submitOrder } = useSampleCommerce();
  const navigate = useNavigate();
  const lock = useRef(false);
  const active = useRef(true);
  const [isPending, setIsPending] = useState(false);
  const [error, setError] = useState(null);
  const [hasAgreed, setHasAgreed] = useState(false);

  useEffect(() => {
    active.current = true;
    return () => {
      active.current = false;
    };
  }, []);

  if (!draft) {
    return (
      <section className="mx-auto max-w-2xl">
        <p className="text-xs font-bold tracking-[0.18em] text-secondary">
          ORDER
        </p>
        <h1 className="my-3 text-3xl font-black">주문 확인</h1>
        <EmptyState>
          선택한 상품이 없습니다. 상품과 사이즈를 다시 선택해 주세요.
        </EmptyState>
        <Link className="mt-6 inline-block font-bold underline" to="/products">
          상품 선택으로
        </Link>
      </section>
    );
  }

  const { product, option, quantity } = draft;
  const isSample = draft.source !== 'api';
  const requiresReselection =
    !isSample && (error?.status === 404 || error?.status === 409);
  async function handleSubmit(event) {
    event.preventDefault();
    if (lock.current || !hasAgreed || requiresReselection) return;
    lock.current = true;
    setIsPending(true);
    setError(null);
    try {
      const order = await submitOrder();
      if (active.current) {
        navigate((isSample ? '/orders/sample/' : '/orders/') + order.id, {
          replace: true,
          state: { completed: true },
        });
      }
    } catch (failure) {
      if (active.current) setError(failure);
    } finally {
      lock.current = false;
      if (active.current) setIsPending(false);
    }
  }

  return (
    <section className="mx-auto max-w-3xl">
      <p className="text-xs font-bold tracking-[0.18em] text-secondary">
        ORDER
      </p>
      <h1 className="mb-3 mt-2 text-3xl font-black sm:text-4xl">주문 확인</h1>
      <p className="mb-7 text-sm leading-relaxed text-secondary">
        {isSample
          ? 'MOCK 체험입니다. 서버에 주문하지 않으며 실제 결제·배송은 발생하지 않습니다.'
          : '주문을 확정하면 서버에 주문이 생성되고 재고가 차감됩니다. 실제 결제·배송은 제공하지 않습니다.'}
      </p>
      <div className="mb-5 rounded-card border border-border p-4 sm:p-5">
        <p className="mb-4 text-xs font-bold tracking-wider text-secondary">
          선택 상품
        </p>
        <div className="flex items-center gap-4 sm:gap-6">
          <ProductImage
            name={product.name}
            imageUrl={product.imageUrl}
            className="w-24 shrink-0 sm:w-32"
          />
          <div className="min-w-0">
            <p className="text-xs font-bold text-secondary">{product.brand}</p>
            <h2 className="mt-1 break-words font-bold">{product.name}</h2>
            <p className="mt-2 text-sm text-secondary">
              {option.sizeMm} mm · {quantity}개
            </p>
          </div>
        </div>
      </div>
      <OrderSummary
        order={{
          productName: product.name,
          brand: product.brand,
          sizeMm: option.sizeMm,
          quantity,
          unitPrice: product.price,
          totalPrice: product.price * quantity,
          source: isSample ? 'sample' : 'estimate',
        }}
      />
      <form
        onSubmit={handleSubmit}
        className="mt-6 space-y-6 rounded-card bg-surface p-5 sm:p-6"
        aria-busy={isPending}
      >
        <label className="flex min-h-11 items-start gap-3 text-sm leading-relaxed">
          <input
            className="mt-1 size-4 accent-primary"
            type="checkbox"
            checked={hasAgreed}
            disabled={isPending}
            onChange={(event) => setHasAgreed(event.target.checked)}
          />
          {isSample
            ? '실제 주문이 아닌 샘플 체험임을 확인했습니다.'
            : '주문 생성 시 재고가 차감되고 실제 결제는 진행되지 않음을 확인했습니다.'}
        </label>
        {error && (
          <p role="alert" className="text-sm text-danger-text">
            {error.message}
          </p>
        )}
        {requiresReselection && (
          <Link
            to={'/products/' + product.id}
            className="inline-flex min-h-11 items-center font-bold underline"
          >
            최신 사이즈·재고 다시 선택
          </Link>
        )}
        <Button
          type="submit"
          className="w-full"
          disabled={!hasAgreed || isPending || requiresReselection}
        >
          {isPending
            ? isSample
              ? '샘플 처리 중…'
              : '주문 요청 중…'
            : error
              ? requiresReselection
                ? '상품 옵션 다시 선택'
                : isSample
                  ? '동일한 샘플 요청 재시도'
                  : '같은 주문으로 재시도'
              : isSample
                ? '샘플 주문 체험'
                : '주문 확정'}
        </Button>
        <Link
          to={'/products/' + product.id}
          className="inline-block min-h-11 py-3 text-sm font-bold underline"
          aria-disabled={isPending}
        >
          상품·옵션 다시 선택
        </Link>
      </form>
      <p className="mt-5 text-xs leading-relaxed text-secondary">
        {isSample
          ? '표시 금액은 가상 데이터입니다.'
          : '표시 금액은 상품 정보 기준 예상치입니다. 최종 금액과 재고는 주문 응답의 서버 계산값을 따릅니다.'}
      </p>
    </section>
  );
}
