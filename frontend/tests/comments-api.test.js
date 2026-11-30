import { test } from 'node:test';
import assert from 'node:assert/strict';
import { apiClient } from '../src/api/api-client.js';
import { setSession } from '../src/features/auth/auth-store.js';
import {
  listReviewComments,
  createReviewComment,
  updateReviewComment,
  deleteReviewComment,
  deleteProductReview,
} from '../src/api/engagement-api.js';

test('comment CRUD and review deletion preserve the HTTP contract and authenticated ownership fields', async () => {
  const previous = apiClient.defaults.adapter;
  const calls = [];
  const comment = {
    id: 5,
    reviewId: 8,
    content: '댓글',
    nickname: '회원',
    mine: true,
    createdAt: '2026-11-30T10:00:00',
    updatedAt: '2026-11-30T10:00:00',
  };
  setSession({ token: 'comment-test' });
  apiClient.defaults.adapter = async (config) => {
    calls.push(config);
    return {
      config,
      status: config.method === 'delete' ? 204 : 200,
      headers: {},
      data:
        config.method === 'get'
          ? {
              content: [comment],
              page: 2,
              size: 20,
              totalElements: 41,
              totalPages: 3,
            }
          : comment,
    };
  };
  try {
    const result = await listReviewComments('8', { page: 2 });
    assert.equal(result.items[0].mine, true);
    assert.equal(result.items[0].id, '5');
    await createReviewComment('8', '댓글');
    await updateReviewComment('5', '수정');
    await deleteReviewComment('5');
    await deleteProductReview('8');
    assert.deepEqual(
      calls.map((c) => [c.method, c.url]),
      [
        ['get', '/reviews/8/comments'],
        ['post', '/reviews/8/comments'],
        ['patch', '/comments/5'],
        ['delete', '/comments/5'],
        ['delete', '/reviews/8'],
      ],
    );
    assert.deepEqual(calls[0].params, { page: 2, size: 20 });
    assert.deepEqual(JSON.parse(calls[1].data), { content: '댓글' });
    assert.deepEqual(JSON.parse(calls[2].data), { content: '수정' });
    assert.ok(
      calls.every((c) => c.headers.Authorization === 'Bearer comment-test'),
    );
  } finally {
    apiClient.defaults.adapter = previous;
    setSession(null);
  }
});
