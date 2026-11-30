import { createSampleAdminService } from './mocks/admin-products.js';
import { productDataSource } from './products-api.js';
import {
  getAdminProduct,
  listAdminBrands,
  listAdminProducts,
  removeAdminProduct,
  saveAdminProduct,
} from './admin-products-api.js';

export const adminDataSource =
  import.meta.env?.VITE_ADMIN_DATA_SOURCE === 'mock' ||
  (import.meta.env?.VITE_ADMIN_DATA_SOURCE !== 'api' &&
    productDataSource === 'mock')
    ? 'mock'
    : 'api';

export function createAdminService() {
  if (adminDataSource === 'mock') return createSampleAdminService();
  let requiresReload = false;
  return {
    listBrands: listAdminBrands,
    list: listAdminProducts,
    async get(productId) {
      const product = await getAdminProduct(productId);
      requiresReload = false;
      return product;
    },
    async save(input, productId) {
      if (requiresReload) {
        throw new Error(
          '이전 저장이 일부 반영되어 재시도를 막았습니다. 목록으로 돌아가 상품을 다시 열어 최신 상태를 확인해 주세요.',
        );
      }
      try {
        return await saveAdminProduct(input, productId);
      } catch (error) {
        if (error.code === 'PARTIAL_ADMIN_UPDATE') requiresReload = true;
        throw error;
      }
    },
    remove: removeAdminProduct,
  };
}
