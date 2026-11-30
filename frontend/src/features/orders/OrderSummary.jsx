export default function OrderSummary({ order }) {
  const amountLabel =
    order.source === 'api'
      ? '주문 금액'
      : order.source === 'estimate'
        ? '예상 금액'
        : '샘플 금액';
  return (
    <dl className="grid grid-cols-[minmax(5.5rem,auto)_1fr] gap-x-4 gap-y-4 rounded-card border border-border bg-background p-5 text-sm sm:p-6">
      <dt className="text-secondary">상품</dt>
      <dd className="break-words font-bold">{order.productName}</dd>
      {order.brand && (
        <>
          <dt className="text-secondary">브랜드</dt>
          <dd>{order.brand}</dd>
        </>
      )}
      <dt className="text-secondary">사이즈</dt>
      <dd>{order.sizeMm} mm</dd>
      <dt className="text-secondary">수량</dt>
      <dd>{order.quantity}개</dd>
      <dt className="text-secondary">단가</dt>
      <dd>{order.unitPrice.toLocaleString('ko-KR')}원</dd>
      <dt className="border-t border-border pt-4 font-bold text-primary">
        {amountLabel}
      </dt>
      <dd className="border-t border-border pt-4 text-lg font-black">
        {order.totalPrice.toLocaleString('ko-KR')}원
      </dd>
    </dl>
  );
}
