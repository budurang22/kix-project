package com.kix.domain.product.dto;

import com.kix.domain.product.entity.Brand;

public record BrandResponse(Long id, String name) {

    public static BrandResponse from(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName());
    }
}
