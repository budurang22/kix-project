package com.kix.domain.order.dto;

import com.kix.domain.order.entity.Order;

public record OrderResponse(
        Long id,
        String orderNumber,
        Long productOptionId,
        String productName,
        int sizeMm,
        int quantity,
        int unitPrice,
        long totalPrice,
        String status) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getProductOption().getId(),
                order.getProductName(),
                order.getSizeMm(),
                order.getQuantity(),
                order.getUnitPrice(),
                order.getTotalPrice(),
                order.getStatus().name());
    }
}
