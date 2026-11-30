import { test } from 'node:test';
import assert from 'node:assert/strict';
import { apiClient } from '../src/api/api-client.js';
import {
  getAdminProduct,
  listAdminBrands,
  listAdminProducts,
  removeAdminProduct,
  saveAdminProduct,
} from '../src/api/admin-products-api.js';
import { setSession } from '../src/features/auth/auth-store.js';

const product = {
  id: 301,
  brandId: 1,
  brandName: 'Nike',
  name: 'KIX Runner',
  price: 139000,
  description: 'Demo',
  imageUrl: '/images/demo.webp',
  status: 'ON_SALE',
  soldOut: false,
  totalStock: 4,
  options: [{ id: 802, sizeMm: 270, stock: 4 }],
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

test('admin list maps only documented filters and bearer auth', async () => {
  setSession({ token: 'admin-token' });
  let request;
  const result = await withAdapter(
    async (config) => {
      request = config;
      return respond(config, {
        content: [{ ...product, optionCount: 1 }],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
      });
    },
    () =>
      listAdminProducts({
        query: ' runner ',
        status: 'STOPPED',
        brandId: 1,
        page: 0,
      }),
  );
  assert.equal(request.url, '/admin/products');
  assert.deepEqual(request.params, {
    page: 0,
    size: 20,
    keyword: 'runner',
    status: 'STOPPED',
    brandId: 1,
  });
  assert.equal(request.headers.Authorization, 'Bearer admin-token');
  assert.equal(result.items[0].totalStock, 4);
  assert.equal(result.items[0].options, undefined);
  setSession(null);
});

test('brands and admin detail use their documented response records', async () => {
  const calls = [];
  const result = await withAdapter(
    async (config) => {
      calls.push(config.url);
      return respond(
        config,
        config.url === '/brands' ? [{ id: 1, name: 'Nike' }] : product,
      );
    },
    async () => ({
      brands: await listAdminBrands(),
      item: await getAdminProduct('301'),
    }),
  );
  assert.deepEqual(calls, ['/brands', '/admin/products/301']);
  assert.deepEqual(result.brands, [{ id: '1', name: 'Nike' }]);
  assert.equal(result.item.options[0].id, '802');
});

test('create sends option DTOs; updates use stock delta and add options separately', async () => {
  const calls = [];
  await withAdapter(
    async (config) => {
      calls.push(config);
      if (config.url === '/products' && config.method === 'post')
        return respond(config, product, 201);
      if (config.url === '/products/301' && config.method === 'patch')
        return respond(config, product);
      if (config.url.includes('/options/802'))
        return respond(config, { id: 802, sizeMm: 275, stock: 6 });
      if (config.url === '/products/301/options')
        return respond(config, { id: 803, sizeMm: 280, stock: 1 }, 201);
      return respond(config, {
        ...product,
        options: [...product.options, { id: 803, sizeMm: 280, stock: 1 }],
        totalStock: 7,
      });
    },
    async () => {
      await saveAdminProduct(
        {
          brandId: '1',
          name: 'KIX Runner',
          price: '139000',
          description: 'Demo',
          imageUrl: '',
          status: 'ON_SALE',
          options: [
            {
              id: '802',
              sizeMm: '275',
              stock: '6',
              originalSizeMm: 270,
              originalStock: 4,
            },
            { sizeMm: '280', stock: '1' },
          ],
        },
        '301',
      );
      await saveAdminProduct({
        brandId: '1',
        name: 'New Runner',
        price: '99000',
        description: '',
        imageUrl: '',
        status: 'ON_SALE',
        options: [{ sizeMm: '260', stock: '2' }],
      });
    },
  );
  const optionPatch = calls.find((config) =>
    config.url.includes('/options/802'),
  );
  assert.deepEqual(JSON.parse(optionPatch.data), {
    sizeMm: 275,
    stockDelta: 2,
  });
  const optionPost = calls.find(
    (config) => config.url === '/products/301/options',
  );
  assert.deepEqual(JSON.parse(optionPost.data), { sizeMm: 280, stock: 1 });
  const create = calls.find(
    (config) => config.url === '/products' && config.method === 'post',
  );
  assert.deepEqual(JSON.parse(create.data).options, [
    { sizeMm: 260, stock: 2 },
  ]);
});

test('logical delete sends DELETE without fabricating a response body', async () => {
  let request;
  const result = await withAdapter(
    async (config) => {
      request = config;
      return respond(config, undefined, 204);
    },
    () => removeAdminProduct('301'),
  );
  assert.equal(request.method, 'delete');
  assert.equal(request.url, '/products/301');
  assert.deepEqual(result, { id: '301', deleted: true });
});
