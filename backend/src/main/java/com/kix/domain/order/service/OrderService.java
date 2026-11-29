package com.kix.domain.order.service;

import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.order.dto.OrderResponse;
import com.kix.domain.order.entity.Order;
import com.kix.domain.order.exception.IdempotencyKeyConflictException;
import com.kix.domain.order.exception.OrderNotFoundException;
import com.kix.domain.order.repository.OrderRepository;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.exception.ProductOptionNotFoundException;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.global.response.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final MemberRepository memberRepository;
    private final ProductOptionRepository productOptionRepository;

    public OrderService(OrderRepository orderRepository, MemberRepository memberRepository, ProductOptionRepository productOptionRepository) {
        this.orderRepository = orderRepository;
        this.memberRepository = memberRepository;
        this.productOptionRepository = productOptionRepository;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Order createOrder(Long memberId, Long productOptionId, int quantity, String idempotencyKey) {
        return place(memberId, productOptionId, quantity, idempotencyKey).order();
    }

    /**
     * 컨트롤러용 주문 생성. 새로 만들었는지(201), 같은 키로 이미 있던 주문인지(200)를 함께 돌려준다.
     * 엔티티가 영속성 컨텍스트 밖으로 나가기 전에 응답 DTO로 바꾼다.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResult placeOrder(Long memberId, Long productOptionId, int quantity, String idempotencyKey) {
        Placed placed = place(memberId, productOptionId, quantity, idempotencyKey);
        OrderResponse response = OrderResponse.from(placed.order());
        return placed.created() ? OrderResult.created(response) : OrderResult.replayed(response);
    }

    /** 트랜잭션 밖(Facade)에서 쓰는 키 조회. 같은 키·같은 내용이면 기존 주문, 다른 내용이면 충돌 예외. */
    @Transactional(readOnly = true)
    public Optional<OrderResult> findReplay(Long memberId, Long productOptionId, int quantity, String idempotencyKey) {
        return orderRepository.findByMemberIdAndIdempotencyKey(memberId, idempotencyKey)
                .map(order -> OrderResult.replayed(OrderResponse.from(requireSameRequest(order, productOptionId, quantity))));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getMyOrders(Long memberId, Pageable pageable) {
        return PageResponse.from(orderRepository.findByMemberId(memberId, pageable).map(OrderResponse::from));
    }

    /** 남의 주문과 없는 주문을 구분하지 않는다(존재 여부를 숨긴다). */
    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(Long memberId, Long orderId) {
        return orderRepository.findByIdAndMemberId(orderId, memberId)
                .map(OrderResponse::from)
                .orElseThrow(OrderNotFoundException::new);
    }

    private Placed place(Long memberId, Long productOptionId, int quantity, String idempotencyKey) {
        ProductOption option = productOptionRepository.findByIdForUpdate(productOptionId)
                .orElseThrow(ProductOptionNotFoundException::new);

        Member member = memberRepository.findById(memberId).orElseThrow();

        // NOTE: 락을 잡은 뒤에 키를 다시 확인한다. 먼저 끝난 같은 키 요청을 재고 부족으로 오판하지 않기 위함 (DEC-032)
        Optional<Order> existing = orderRepository.findByMemberIdAndIdempotencyKey(memberId, idempotencyKey);
        if (existing.isPresent()) {
            return new Placed(requireSameRequest(existing.get(), productOptionId, quantity), false);
        }

        return new Placed(orderRepository.save(Order.create(member, option, quantity, idempotencyKey)), true);
    }

    private Order requireSameRequest(Order order, Long productOptionId, int quantity) {
        if (!order.isSameRequest(productOptionId, quantity)) {
            throw new IdempotencyKeyConflictException();
        }
        return order;
    }

    private record Placed(Order order, boolean created) {
    }
}
