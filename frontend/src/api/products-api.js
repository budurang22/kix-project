import { apiClient } from './api-client.js';
import { createProductReader } from './product-reader.js';
import {
  getMockProduct,
  listMockProducts,
  mockBrands,
} from './mocks/products.js';
import { toProductSummary } from '../utils/product-summary.js';
// Actual product API is the Vite default; tests or design previews opt into mocks explicitly. API errors never fall back to mocks.
export const productDataSource =
  import.meta.env === undefined ||
  import.meta.env?.VITE_PRODUCT_DATA_SOURCE === 'mock'
    ? 'mock'
    : 'api';
const reader = createProductReader(apiClient);
export async function listProducts(params) {
  if (productDataSource === 'api') return reader.list(params);
  const result = await listMockProducts(params);
  return { ...result, items: result.items.map(toProductSummary) };
}
export async function listAllProducts({ size = 20 } = {}) {
  const firstPage = await listProducts({ page: 0, size });
  if (firstPage.totalPages <= 1) return firstPage.items;
  const remainingPages = await Promise.all(
    Array.from({ length: firstPage.totalPages - 1 }, (_, index) =>
      listProducts({ page: index + 1, size }),
    ),
  );
  return [firstPage, ...remainingPages].flatMap((page) => page.items);
}
export const getProduct =
  productDataSource === 'api' ? reader.detail : getMockProduct;
// Reserved for sample management forms. There is no confirmed live brand list endpoint.
export const productBrands = mockBrands;
