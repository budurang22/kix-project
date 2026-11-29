package com.kix.domain.product.dto;

import com.kix.domain.product.entity.ProductOption;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 옵션 수정. 재고는 두 방식 중 하나만 쓴다.
 * - stock: 재고를 그 값으로 정한다(실사 후 맞추기). 같은 시각의 주문 수량을 덮어쓸 수 있다.
 * - stockDelta: 입고(+)·출고(-) 수량만큼 늘리거나 줄인다. 주문과 경쟁해도 판매 수량이 보존되므로 운영 중에는 이쪽을 권한다.
 */
public record AdminOptionUpdateRequest(
        @Min(ProductOption.MIN_SIZE_MM) @Max(ProductOption.MAX_SIZE_MM) Integer sizeMm,
        @Min(0) Integer stock,
        Integer stockDelta) {

    @AssertTrue(message = "sizeMm, stock, stockDelta 중 하나 이상이 필요합니다.")
    public boolean isAnyFieldPresent() {
        return sizeMm != null || stock != null || stockDelta != null;
    }

    @AssertTrue(message = "stock과 stockDelta는 함께 보낼 수 없습니다.")
    public boolean isStockOrDeltaOnly() {
        return stock == null || stockDelta == null;
    }
}
