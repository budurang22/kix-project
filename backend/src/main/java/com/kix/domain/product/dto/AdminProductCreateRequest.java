package com.kix.domain.product.dto;

import com.kix.domain.product.entity.ProductStatus;
import com.kix.global.validation.VisibleText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Objects;

/** 상품 등록. status를 생략하면 판매 중(ON_SALE)이다. 이미지는 업로드가 아니라 URL 문자열만 받는다. */
public record AdminProductCreateRequest(
        @NotNull Long brandId,
        @NotNull
        @Pattern(regexp = VisibleText.REGEX, message = "상품명은 보이는 글자가 있어야 합니다.")
        @Size(max = 200) String name,
        @NotNull @Min(1) Integer price,
        @Size(max = 5000) String description,
        @Size(max = 500) String imageUrl,
        ProductStatus status,
        @Size(max = 30) List<@NotNull @Valid AdminOptionRequest> options) {

    @AssertTrue(message = "같은 사이즈의 옵션을 중복해서 보낼 수 없습니다.")
    public boolean isOptionSizesUnique() {
        if (options == null) {
            return true;
        }
        long total = options.stream().filter(Objects::nonNull).count();
        long distinct = options.stream().filter(Objects::nonNull).map(AdminOptionRequest::sizeMm).distinct().count();
        return total == distinct;
    }
}
