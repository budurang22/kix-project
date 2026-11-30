package com.kix.domain.product.dto;

import com.kix.domain.product.entity.ProductOption;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 옵션 등록 요청. 사이즈는 150~350mm(DB CHECK와 같음), 재고는 0 이상이다. */
public record AdminOptionRequest(
        @NotNull @Min(ProductOption.MIN_SIZE_MM) @Max(ProductOption.MAX_SIZE_MM) Integer sizeMm,
        @NotNull @Min(0) Integer stock) {
}
