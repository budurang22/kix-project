import { test } from 'node:test';
import assert from 'node:assert/strict';
import { apiClient } from '../src/api/api-client.js';
import {
  createProductReview,
  listMyLikes,
  listMyReviews,
  listProductReviews,
  setProductLiked,
  updateProductReview,
} from '../src/api/engagement-api.js';
import { setSession } from '../src/features/auth/auth-store.js';

const product = {
  id: 112,
  brandId: 14,
  brandName: 'Nike',
  name: 'Air Force 1',
  price: 149000,
  imageUrl: '/images/products/nike/air-force-1.webp',
  status: 'ON_SALE',
  soldOut: false,
};
const review = {
  id: 22,
  productId: 107,
  productName: '530',
  nickname: '리뷰buyer',
  rating: 5,
  content: '편합니다.',
  createdAt: '2026-11-29T13:47:25.287223',
  updatedAt: '2026-11-29T13:47:25.287223',
  mine: true,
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

test('likes use the documented idempotent PUT/DELETE and authenticated member page', async () => {
  setSession({ token: 'engagement-token' });
  const requests = [];
  await withAdapter(
    async (config) => {
      requests.push(config);
      return respond(config, undefined, 204);
    },
    async () => {
      await setProductLiked('112', true);
      await setProductLiked('112', false);
    },
  );
  assert.deepEqual(
    requests.map(({ method, url }) => [method, url]),
    [
      ['put', '/products/112/likes'],
      ['delete', '/products/112/likes'],
    ],
  );
  assert.ok(
    requests.every(
      (request) => request.headers.Authorization === 'Bearer engagement-token',
    ),
  );

  let listRequest;
  const likes = await withAdapter(
    async (config) => {
      listRequest = config;
      return respond(config, {
        content: [product],
        page: 1,
        size: 20,
        totalElements: 21,
        totalPages: 2,
      });
    },
    () => listMyLikes({ page: 1, size: 20 }),
  );
  assert.equal(listRequest.url, '/members/me/likes');
  assert.deepEqual(listRequest.params, { page: 1, size: 20 });
  assert.equal(likes.items[0].source, 'api');
  assert.equal(likes.totalPages, 2);
  setSession(null);
});

test('review list, create and partial update use documented routes and DTO fields', async () => {
  setSession({ token: 'review-token' });
  const requests = [];
  const pageResponse = {
    content: [review],
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
  };
  await withAdapter(
    async (config) => {
      requests.push(config);
      if (config.method === 'get') return respond(config, pageResponse);
      if (config.method === 'post') return respond(config, review, 201);
      return respond(config, review);
    },
    async () => {
      assert.equal((await listProductReviews('107')).items[0].mine, true);
      assert.equal((await listMyReviews()).items[0].nickname, review.nickname);
      await createProductReview('107', { rating: 5, content: '편합니다.' });
      await updateProductReview('22', { content: '더 편합니다.' });
    },
  );
  assert.deepEqual(
    requests.map(({ method, url }) => [method, url]),
    [
      ['get', '/products/107/reviews'],
      ['get', '/members/me/reviews'],
      ['post', '/products/107/reviews'],
      ['patch', '/reviews/22'],
    ],
  );
  assert.deepEqual(requests[0].params, { page: 0, size: 20 });
  assert.deepEqual(JSON.parse(requests[2].data), {
    rating: 5,
    content: '편합니다.',
  });
  assert.deepEqual(JSON.parse(requests[3].data), { content: '더 편합니다.' });
  assert.ok(
    requests.every(
      (request) => request.headers.Authorization === 'Bearer review-token',
    ),
  );
  setSession(null);
});

test('malformed engagement pages and reviews fail visibly', async () => {
  await assert.rejects(
    withAdapter(
      async (config) =>
        respond(config, {
          content: [product],
          page: 0,
          size: 0,
          totalElements: 1,
          totalPages: 1,
        }),
      () => listMyLikes(),
    ),
    { code: 'INVALID_ENGAGEMENT_RESPONSE' },
  );
  await assert.rejects(
    withAdapter(
      async (config) => respond(config, { ...review, mine: 'true' }, 201),
      () => createProductReview('107', { rating: 5, content: 'x' }),
    ),
    { code: 'INVALID_ENGAGEMENT_RESPONSE' },
  );
});
