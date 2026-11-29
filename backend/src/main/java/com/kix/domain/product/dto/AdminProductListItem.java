package com.kix.domain.product.dto;

import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;

import java.util.List;

/** 관리자 상품 목록 항목. 공개 목록과 달리 판매 중지 상품이 포함되고 옵션 수·총재고가 있다. */
public record AdminProductListItem(
        Long id,
        Long brandId,
        String brandName,
        String name,
        int price,
        String imageUrl,
        ProductStatus status,
        int optionCount,
        long totalStock,
        boolean soldOut) {

    public static AdminProductListItem from(Product product, List<ProductOption> options) {
        long totalStock = options.stream().mapToLong(ProductOption::getStock).sum();
        return new AdminProductListItem(
                product.getId(),
                product.getBrand().getId(),
                product.getBrand().getName(),
                product.getName(),
                product.getPrice(),
                product.getImageUrl(),
                product.getStatus(),
                options.size(),
                totalStock,
                totalStock == 0);
    }
}
