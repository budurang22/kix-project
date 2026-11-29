package com.kix.domain.order.service;

import com.kix.domain.order.dto.OrderCreateRequest;
import com.kix.domain.order.exception.InvalidIdempotencyKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 주문 생성의 바깥 흐름을 맡는다. 이 클래스에는 @Transactional을 붙이지 않는다.
 * 각 단계가 서로 다른 트랜잭션이어야 UNIQUE 충돌로 롤백된 뒤에도 기존 주문을 조회할 수 있다.
 * (같은 트랜잭션 안에서 예외를 잡으면 이미 rollback-only 라서 조회를 이어갈 수 없다.)
 */
@Service
public class OrderFacade {

    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z0-9_-]{16,64}");

    private final OrderService orderService;

    public OrderFacade(OrderService orderService) {
        this.orderService = orderService;
    }

    public OrderResult placeOrder(Long memberId, OrderCreateRequest request, String idempotencyKey) {
        if (idempotencyKey == null || !KEY_PATTERN.matcher(idempotencyKey).matches()) {
            throw new InvalidIdempotencyKeyException();
        }
        Long optionId = request.productOptionId();
        int quantity = request.quantity();

        // 1. 락 없이 먼저 확인: 이미 처리된 키면 옵션 락을 잡지 않고 바로 응답한다
        Optional<OrderResult> replay = orderService.findReplay(memberId, optionId, quantity, idempotencyKey);
        if (replay.isPresent()) {
            return replay.get();
        }

        try {
            // 2. 옵션 락 → 키 재확인 → 재고 확인·차감 → 저장 (한 트랜잭션)
            return orderService.placeOrder(memberId, optionId, quantity, idempotencyKey);
        } catch (DataIntegrityViolationException e) {
            // 3. UNIQUE(member_id, idempotency_key) 충돌: 위 트랜잭션은 롤백됐다(재고 차감 포함).
            //    별도 트랜잭션으로 먼저 저장된 주문을 다시 읽어 같은 내용이면 200, 다르면 409.
            return orderService.findReplay(memberId, optionId, quantity, idempotencyKey)
                    .orElseThrow(() -> e);
        }
    }
}
