package com.kix.domain.order.service;

import com.kix.domain.order.dto.OrderResponse;

/** created = true 이면 이번 요청으로 새로 만든 주문(201), false 이면 같은 키로 이미 있던 주문(200). */
public record OrderResult(OrderResponse order, boolean created) {

    public static OrderResult created(OrderResponse order) {
        return new OrderResult(order, true);
    }

    public static OrderResult replayed(OrderResponse order) {
        return new OrderResult(order, false);
    }
}
