package com.kix.domain.product.dto;

import com.kix.domain.product.entity.ProductStatus;
import com.kix.global.validation.VisibleText;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 바꿀 항목만 보낸다(보내지 않은 항목은 그대로). 하나도 없으면 400이다.
 * description·imageUrl은 빈 문자열을 보내면 값이 지워진다. status로 판매 상태(ON_SALE/STOPPED)를 바꾼다.
 */
public record AdminProductUpdateRequest(
        Long brandId,
        @Size(max = 200) @Pattern(regexp = VisibleText.REGEX, message = "상품명은 보이는 글자가 있어야 합니다.") String name,
        @Min(1) Integer price,
        @Size(max = 5000) String description,
        @Size(max = 500) String imageUrl,
        ProductStatus status) {

    @AssertTrue(message = "수정할 항목이 필요합니다.")
    public boolean isAnyFieldPresent() {
        return brandId != null || name != null || price != null || description != null
                || imageUrl != null || status != null;
    }
}
