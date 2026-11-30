import { apiClient } from './api-client.js';

function invalid() {
  const error = new Error('관리자 상품 응답 형식을 확인할 수 없습니다.');
  error.code = 'INVALID_ADMIN_PRODUCT_RESPONSE';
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

function mapOption(value) {
  const dto = object(value);
  if (
    !Number.isSafeInteger(dto.sizeMm) ||
    dto.sizeMm < 150 ||
    dto.sizeMm > 350 ||
    !Number.isSafeInteger(dto.stock) ||
    dto.stock < 0
  )
    invalid();
  return { id: id(dto.id), sizeMm: dto.sizeMm, stock: dto.stock };
}

function text(value) {
  if (typeof value !== 'string' || !value.trim()) invalid();
  return value;
}

function mapProduct(value) {
  const dto = object(value);
  if (
    !['ON_SALE', 'STOPPED'].includes(dto.status) ||
    typeof dto.soldOut !== 'boolean' ||
    !Number.isSafeInteger(dto.price) ||
    dto.price < 1 ||
    (dto.description != null && typeof dto.description !== 'string') ||
    (dto.imageUrl != null && typeof dto.imageUrl !== 'string') ||
    !Array.isArray(dto.options) ||
    !Number.isSafeInteger(dto.totalStock) ||
    dto.totalStock < 0
  )
    invalid();
  return {
    source: 'api',
    id: id(dto.id),
    brandId: id(dto.brandId),
    brand: text(dto.brandName),
    name: text(dto.name),
    price: dto.price,
    description: dto.description ?? '',
    imageUrl: dto.imageUrl ?? '',
    status: dto.status,
    soldOut: dto.soldOut,
    totalStock: dto.totalStock,
    options: dto.options.map(mapOption),
  };
}

function mapListItem(value) {
  const dto = object(value);
  if (
    !['ON_SALE', 'STOPPED'].includes(dto.status) ||
    typeof dto.soldOut !== 'boolean' ||
    !Number.isSafeInteger(dto.price) ||
    dto.price < 1 ||
    !Number.isSafeInteger(dto.optionCount) ||
    dto.optionCount < 0 ||
    !Number.isSafeInteger(dto.totalStock) ||
    dto.totalStock < 0
  )
    invalid();
  return {
    source: 'api',
    id: id(dto.id),
    brandId: id(dto.brandId),
    brand: text(dto.brandName),
    name: text(dto.name),
    price: dto.price,
    imageUrl: dto.imageUrl ?? null,
    status: dto.status,
    soldOut: dto.soldOut,
    optionCount: dto.optionCount,
    totalStock: dto.totalStock,
  };
}

function mapPage(value) {
  const dto = object(value);
  if (
    !Array.isArray(dto.content) ||
    !Number.isSafeInteger(dto.page) ||
    !Number.isSafeInteger(dto.size) ||
    dto.size < 1 ||
    !Number.isSafeInteger(dto.totalElements) ||
    !Number.isSafeInteger(dto.totalPages) ||
    dto.content.length > dto.size
  )
    invalid();
  return {
    items: dto.content.map(mapListItem),
    page: dto.page,
    size: dto.size,
    total: dto.totalElements,
    totalPages: dto.totalPages,
  };
}

export async function listAdminBrands() {
  const response = await apiClient.get('/brands');
  if (!Array.isArray(response.data)) invalid();
  return response.data.map((brand) => {
    const dto = object(brand);
    if (typeof dto.name !== 'string' || !dto.name.trim()) invalid();
    return { id: id(dto.id), name: dto.name };
  });
}

export async function listAdminProducts({
  query = '',
  status = '',
  brandId,
  page = 0,
  size = 20,
} = {}) {
  const params = { page, size };
  if (query.trim()) params.keyword = query.trim();
  if (status) params.status = status;
  if (brandId) params.brandId = brandId;
  const response = await apiClient.get('/admin/products', { params });
  return mapPage(response.data);
}

export async function getAdminProduct(productId) {
  const response = await apiClient.get(
    `/admin/products/${encodeURIComponent(productId)}`,
  );
  return mapProduct(response.data);
}

export async function saveAdminProduct(input, productId) {
  const options = input.options.map((option) => ({
    id: option.id,
    sizeMm: Number(option.sizeMm),
    stock: Number(option.stock),
    originalStock: option.originalStock,
  }));
  const common = {
    brandId: Number(input.brandId),
    name: input.name.trim(),
    price: Number(input.price),
    description: input.description,
    imageUrl: input.imageUrl,
    status: input.status,
  };

  if (!productId) {
    const response = await apiClient.post('/products', {
      ...common,
      options: options.map(({ sizeMm, stock }) => ({ sizeMm, stock })),
    });
    return mapProduct(response.data);
  }

  let changed = false;
  try {
    await apiClient.patch(`/products/${encodeURIComponent(productId)}`, common);
    changed = true;
    for (const option of options) {
      if (option.id) {
        const original = input.options.find((item) => item.id === option.id);
        const update = {};
        if (option.sizeMm !== Number(original.originalSizeMm))
          update.sizeMm = option.sizeMm;
        if (option.stock !== Number(original.originalStock))
          update.stockDelta = option.stock - Number(original.originalStock);
        if (Object.keys(update).length)
          await apiClient.patch(
            `/products/${encodeURIComponent(productId)}/options/${encodeURIComponent(option.id)}`,
            update,
          );
      } else {
        await apiClient.post(
          `/products/${encodeURIComponent(productId)}/options`,
          { sizeMm: option.sizeMm, stock: option.stock },
        );
      }
    }
    return await getAdminProduct(productId);
  } catch (error) {
    if (changed) {
      error.message = `${error.message} 상품 기본 정보나 일부 옵션은 저장됐을 수 있습니다. 목록으로 돌아가 최신 상태를 확인한 뒤 다시 수정해 주세요.`;
      error.code = 'PARTIAL_ADMIN_UPDATE';
    }
    throw error;
  }
}

export async function removeAdminProduct(productId) {
  await apiClient.delete(`/products/${encodeURIComponent(productId)}`);
  return { id: String(productId), deleted: true };
}
