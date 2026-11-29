package com.kix.domain.product.dto;

import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;

import java.util.List;

public record ProductDetailResponse(
        Long id,
        Long brandId,
        String brandName,
        String name,
        int price,
        String description,
        String imageUrl,
        ProductStatus status,
        boolean soldOut,
        List<ProductOptionResponse> options,
        long likeCount,
        boolean liked) {

    /** 좋아요 정보는 별도로 조회해 {@link #withLikes}로 붙인다. 여기서는 기본값(0, false)이다. */
    public static ProductDetailResponse from(
            Product product, List<ProductOption> options, boolean soldOut) {
        return new ProductDetailResponse(
                product.getId(),
                product.getBrand().getId(),
                product.getBrand().getName(),
                product.getName(),
                product.getPrice(),
                product.getDescription(),
                product.getImageUrl(),
                product.getStatus(),
                soldOut,
                options.stream().map(ProductOptionResponse::from).toList(),
                0L,
                false);
    }

    public ProductDetailResponse withLikes(long likeCount, boolean liked) {
        return new ProductDetailResponse(
                id, brandId, brandName, name, price, description, imageUrl, status, soldOut, options, likeCount, liked);
    }
}
