package com.kix.domain.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderCreateRequest(
        @NotNull Long productOptionId,
        @Min(1) int quantity) {
}
