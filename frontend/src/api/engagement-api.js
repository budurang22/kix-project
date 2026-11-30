import { apiClient } from './api-client.js';

function invalid() {
  const error = new Error('좋아요 또는 리뷰 응답 형식을 확인할 수 없습니다.');
  error.code = 'INVALID_ENGAGEMENT_RESPONSE';
  throw error;
}

function object(value) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) invalid();
  return value;
}

function id(value) {
  if (typeof value === 'number' && Number.isSafeInteger(value) && value > 0)
    return String(value);
  if (typeof value === 'string' && /^[1-9][0-9]*$/.test(value)) return value;
  invalid();
}

function page(value, mapItem) {
  const dto = object(value);
  if (!Array.isArray(dto.content)) invalid();
  for (const key of ['page', 'size', 'totalElements', 'totalPages']) {
    if (!Number.isSafeInteger(dto[key]) || dto[key] < 0) invalid();
  }
  if (dto.size < 1 || dto.content.length > dto.size) invalid();
  return {
    items: dto.content.map(mapItem),
    page: dto.page,
    size: dto.size,
    total: dto.totalElements,
    totalPages: dto.totalPages,
  };
}

function mapProduct(value) {
  const dto = object(value);
  if (
    !['ON_SALE', 'STOPPED'].includes(dto.status) ||
    typeof dto.soldOut !== 'boolean' ||
    !Number.isSafeInteger(dto.price) ||
    dto.price < 1 ||
    (dto.imageUrl != null && typeof dto.imageUrl !== 'string')
  )
    invalid();
  return {
    source: 'api',
    id: id(dto.id),
    brandId: id(dto.brandId),
    brand: dto.brandName,
    name: dto.name,
    price: dto.price,
    imageUrl: dto.imageUrl ?? null,
    status: dto.status,
    soldOut: dto.soldOut,
  };
}

function mapReview(value) {
  const dto = object(value);
  if (
    !Number.isSafeInteger(dto.rating) ||
    dto.rating < 1 ||
    dto.rating > 5 ||
    typeof dto.content !== 'string' ||
    typeof dto.nickname !== 'string' ||
    typeof dto.mine !== 'boolean' ||
    typeof dto.createdAt !== 'string' ||
    typeof dto.updatedAt !== 'string'
  )
    invalid();
  return {
    id: id(dto.id),
    productId: id(dto.productId),
    productName: dto.productName,
    nickname: dto.nickname,
    rating: dto.rating,
    content: dto.content,
    createdAt: dto.createdAt,
    updatedAt: dto.updatedAt,
    mine: dto.mine,
  };
}

export async function setProductLiked(productId, liked) {
  const path = `/products/${encodeURIComponent(productId)}/likes`;
  if (liked) await apiClient.put(path);
  else await apiClient.delete(path);
  return true;
}

export async function listMyLikes({ page: pageNumber = 0, size = 20 } = {}) {
  const response = await apiClient.get('/members/me/likes', {
    params: { page: pageNumber, size },
  });
  return page(response.data, mapProduct);
}

export async function listProductReviews(
  productId,
  { page: pageNumber = 0, size = 20 } = {},
) {
  const response = await apiClient.get(
    `/products/${encodeURIComponent(productId)}/reviews`,
    { params: { page: pageNumber, size } },
  );
  return page(response.data, mapReview);
}

export async function listMyReviews({ page: pageNumber = 0, size = 20 } = {}) {
  const response = await apiClient.get('/members/me/reviews', {
    params: { page: pageNumber, size },
  });
  return page(response.data, mapReview);
}

export async function createProductReview(productId, input) {
  const response = await apiClient.post(
    `/products/${encodeURIComponent(productId)}/reviews`,
    { rating: input.rating, content: input.content },
  );
  return mapReview(response.data);
}

export async function updateProductReview(reviewId, input) {
  const response = await apiClient.patch(
    `/reviews/${encodeURIComponent(reviewId)}`,
    input,
  );
  return mapReview(response.data);
}

export async function deleteProductReview(reviewId) {
  await apiClient.delete(`/reviews/${encodeURIComponent(reviewId)}`);
  return true;
}

function mapComment(value) {
  const dto = object(value);
  if (
    typeof dto.content !== 'string' ||
    typeof dto.nickname !== 'string' ||
    typeof dto.mine !== 'boolean' ||
    typeof dto.createdAt !== 'string' ||
    typeof dto.updatedAt !== 'string'
  )
    invalid();
  return {
    id: id(dto.id),
    reviewId: id(dto.reviewId),
    nickname: dto.nickname,
    content: dto.content,
    mine: dto.mine,
    createdAt: dto.createdAt,
    updatedAt: dto.updatedAt,
  };
}

export async function listReviewComments(
  reviewId,
  { page: pageNumber = 0, size = 20 } = {},
) {
  const response = await apiClient.get(
    `/reviews/${encodeURIComponent(reviewId)}/comments`,
    { params: { page: pageNumber, size } },
  );
  return page(response.data, mapComment);
}

export async function createReviewComment(reviewId, content) {
  const response = await apiClient.post(
    `/reviews/${encodeURIComponent(reviewId)}/comments`,
    { content },
  );
  return mapComment(response.data);
}

export async function updateReviewComment(commentId, content) {
  const response = await apiClient.patch(
    `/comments/${encodeURIComponent(commentId)}`,
    { content },
  );
  return mapComment(response.data);
}

export async function deleteReviewComment(commentId) {
  await apiClient.delete(`/comments/${encodeURIComponent(commentId)}`);
  return true;
}
