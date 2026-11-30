import { test } from 'node:test';
import assert from 'node:assert/strict';
import { apiClient } from '../src/api/api-client.js';
import {
  createOrder,
  getMyOrder,
  listMyOrders,
} from '../src/api/orders-api.js';
import { setSession } from '../src/features/auth/auth-store.js';

const serverOrder = {
  id: 72,
  orderNumber: 'ORD-20261129-992491BF',
  productOptionId: 163,
  productName: 'Dunk Low Panda',
  sizeMm: 270,
  quantity: 2,
  unitPrice: 139000,
  totalPrice: 278000,
  status: 'ORDERED',
};

function respond(config, data, status = 200) {
  return { config, data, status, statusText: 'OK', headers: {} };
}

async function withAdapter(adapter, callback) {
  const previous = apiClient.defaults.adapter;
  apiClient.defaults.adapter = adapter;
  try {
    return await callback();
  } finally {
    apiClient.defaults.adapter = previous;
  }
}

test('order creation sends only option and quantity with the stable key and Bearer token', async () => {
  setSession({ token: 'order-test-token' });
  let request;
  const order = await withAdapter(
    async (config) => {
      request = config;
      return respond(config, serverOrder, 201);
    },
    () =>
      createOrder({
        input: { productOptionId: 163, quantity: 2 },
        idempotencyKey: 'order-intent_0123456789',
      }),
  );

  assert.equal(request.url, '/orders');
  assert.equal(request.method, 'post');
  assert.equal(request.headers['Idempotency-Key'], 'order-intent_0123456789');
  assert.equal(request.headers.Authorization, 'Bearer order-test-token');
  assert.deepEqual(JSON.parse(request.data), {
    productOptionId: 163,
    quantity: 2,
  });
  assert.equal(order.id, '72');
  assert.equal(order.totalPrice, 278000);
  assert.equal(order.source, 'api');

  setSession(null);
});

test('my orders use the observed page contract and order detail uses the member-scoped route', async () => {
  setSession({ token: 'order-list-token' });
  let listRequest;
  const page = await withAdapter(
    async (config) => {
      listRequest = config;
      return respond(config, {
        content: [serverOrder],
        page: 2,
        size: 20,
        totalElements: 41,
        totalPages: 3,
      });
    },
    () => listMyOrders({ page: 2, size: 20 }),
  );
  assert.equal(listRequest.url, '/orders');
  assert.deepEqual(listRequest.params, { page: 2, size: 20 });
  assert.equal(listRequest.headers.Authorization, 'Bearer order-list-token');
  assert.deepEqual(
    { page: page.page, total: page.total, totalPages: page.totalPages },
    { page: 2, total: 41, totalPages: 3 },
  );
  assert.equal(page.items[0].orderNumber, serverOrder.orderNumber);

  let detailRequest;
  const order = await withAdapter(
    async (config) => {
      detailRequest = config;
      return respond(config, serverOrder);
    },
    () => getMyOrder('72'),
  );
  assert.equal(detailRequest.url, '/orders/72');
  assert.equal(order.status, 'ORDERED');

  setSession(null);
});

test('invalid order and page responses fail visibly', async () => {
  await assert.rejects(getMyOrder('not-an-id'), { code: 'INVALID_ORDER_ID' });
  await assert.rejects(
    withAdapter(
      async (config) => respond(config, { content: [] }),
      () => listMyOrders(),
    ),
    { code: 'INVALID_ORDER_PAGE' },
  );
  await assert.rejects(
    withAdapter(
      async (config) =>
        respond(config, { ...serverOrder, totalPrice: 'invalid' }, 200),
      () =>
        createOrder({
          input: { productOptionId: 163, quantity: 1 },
          idempotencyKey: 'order-intent_0123456789',
        }),
    ),
    { code: 'INVALID_ORDER_RESPONSE' },
  );
});
