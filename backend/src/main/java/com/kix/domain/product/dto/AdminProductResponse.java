package com.kix.domain.product.dto;

import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;

import java.util.List;

/** 관리자용 상품 상세. 판매 중지 상품도 볼 수 있고, 옵션 id·재고와 총재고를 포함한다. */
public record AdminProductResponse(
        Long id,
        Long brandId,
        String brandName,
        String name,
        int price,
        String description,
        String imageUrl,
        ProductStatus status,
        boolean soldOut,
        long totalStock,
        List<ProductOptionResponse> options) {

    public static AdminProductResponse from(Product product, List<ProductOption> options) {
        long totalStock = options.stream().mapToLong(ProductOption::getStock).sum();
        return new AdminProductResponse(
                product.getId(),
                product.getBrand().getId(),
                product.getBrand().getName(),
                product.getName(),
                product.getPrice(),
                product.getDescription(),
                product.getImageUrl(),
                product.getStatus(),
                totalStock == 0,
                totalStock,
                options.stream().map(ProductOptionResponse::from).toList());
    }
}
