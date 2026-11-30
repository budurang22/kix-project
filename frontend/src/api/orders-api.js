import { apiClient } from './api-client.js';

function mapOrder(value) {
  const order = {
    ...value,
    id: String(value?.id ?? ''),
    productOptionId: Number(value?.productOptionId),
    productName: value?.productName,
    sizeMm: Number(value?.sizeMm),
    quantity: Number(value?.quantity),
    unitPrice: Number(value?.unitPrice),
    totalPrice: Number(value?.totalPrice),
    status: value?.status,
    source: 'api',
  };
  if (
    !order.id ||
    !order.orderNumber ||
    !order.productName ||
    !order.status ||
    ![
      order.productOptionId,
      order.sizeMm,
      order.quantity,
      order.unitPrice,
      order.totalPrice,
    ].every(Number.isSafeInteger) ||
    order.quantity < 1 ||
    order.totalPrice < 0
  ) {
    const error = new Error('주문 응답 형식이 올바르지 않습니다.');
    error.code = 'INVALID_ORDER_RESPONSE';
    throw error;
  }
  return order;
}

function mapOrderPage(value) {
  if (
    !value ||
    !Array.isArray(value.content) ||
    !Number.isInteger(value.page) ||
    !Number.isInteger(value.size) ||
    !Number.isInteger(value.totalPages) ||
    !Number.isSafeInteger(value.totalElements) ||
    value.page < 0 ||
    value.size < 1 ||
    value.totalPages < 0 ||
    value.totalElements < 0
  ) {
    const error = new Error('주문 목록 응답 형식이 올바르지 않습니다.');
    error.code = 'INVALID_ORDER_PAGE';
    throw error;
  }
  return {
    items: value.content.map(mapOrder),
    page: value.page,
    size: value.size,
    total: value.totalElements,
    totalPages: value.totalPages,
  };
}

export async function createOrder({ input, idempotencyKey }) {
  const response = await apiClient.post('/orders', input, {
    headers: { 'Idempotency-Key': idempotencyKey },
  });
  return mapOrder(response.data);
}

export async function listMyOrders({ page = 0, size = 20 } = {}) {
  const response = await apiClient.get('/orders', { params: { page, size } });
  return mapOrderPage(response.data);
}

export async function getMyOrder(id) {
  if (!/^[1-9][0-9]*$/.test(String(id))) {
    const error = new Error('주문 번호를 확인해 주세요.');
    error.code = 'INVALID_ORDER_ID';
    throw error;
  }
  const response = await apiClient.get('/orders/' + encodeURIComponent(id));
  return mapOrder(response.data);
}
