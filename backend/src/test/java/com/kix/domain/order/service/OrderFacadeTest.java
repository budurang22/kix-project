package com.kix.domain.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kix.domain.order.dto.OrderCreateRequest;
import com.kix.domain.order.dto.OrderResponse;
import com.kix.domain.order.exception.IdempotencyKeyConflictException;
import com.kix.domain.order.exception.InvalidIdempotencyKeyException;
import com.kix.domain.product.exception.InsufficientStockException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;

/** DB 없이 실행되는 Facade 흐름 테스트. 서비스는 Mock으로 대체한다. */
class OrderFacadeTest {

    private static final Long MEMBER_ID = 1L;
    private static final String KEY = "idempotency-key-0123456789";

    private final OrderService orderService = mock(OrderService.class);
    private final OrderFacade facade = new OrderFacade(orderService);

    private final OrderCreateRequest request = new OrderCreateRequest(12L, 2);
    private final OrderResponse response = new OrderResponse(
            7L, "ORD-20261129-3F2A9C1B", 12L, "덩크 로우", 270, 2, 139000, 278000L, "ORDERED");

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "short-key", "key with spaces 0123456789", "특수문자!@#key-0123456789", "한글키한글키한글키한글키한글키한글키"})
    @DisplayName("키가 없거나 형식이 틀리면 서비스를 호출하지 않고 예외가 난다")
    void invalidKey(String key) {
        assertThatThrownBy(() -> facade.placeOrder(MEMBER_ID, request, key))
                .isInstanceOf(InvalidIdempotencyKeyException.class);

        verify(orderService, never()).findReplay(any(), any(), anyInt(), any());
        verify(orderService, never()).placeOrder(any(), any(), anyInt(), any());
    }

    @Test
    @DisplayName("키 길이 경계: 16자와 64자는 통과하고 15자와 65자는 거부한다")
    void keyLengthBoundary() {
        assertThatCode(() -> facade.placeOrder(MEMBER_ID, request, "a".repeat(16))).doesNotThrowAnyException();
        assertThatCode(() -> facade.placeOrder(MEMBER_ID, request, "a_-".repeat(21) + "b")).doesNotThrowAnyException();

        assertThatThrownBy(() -> facade.placeOrder(MEMBER_ID, request, "a".repeat(15)))
                .isInstanceOf(InvalidIdempotencyKeyException.class);
        assertThatThrownBy(() -> facade.placeOrder(MEMBER_ID, request, "a".repeat(65)))
                .isInstanceOf(InvalidIdempotencyKeyException.class);
    }

    @Test
    @DisplayName("이미 처리된 키면 옵션 락 단계(placeOrder)로 가지 않고 기존 주문을 돌려준다")
    void replayBeforePlacing() {
        when(orderService.findReplay(MEMBER_ID, 12L, 2, KEY)).thenReturn(Optional.of(OrderResult.replayed(response)));

        OrderResult result = facade.placeOrder(MEMBER_ID, request, KEY);

        assertThat(result.created()).isFalse();
        assertThat(result.order()).isEqualTo(response);
        verify(orderService, never()).placeOrder(any(), any(), anyInt(), any());
    }

    @Test
    @DisplayName("새 키면 주문을 만들고 created=true를 돌려준다")
    void placeNewOrder() {
        when(orderService.findReplay(MEMBER_ID, 12L, 2, KEY)).thenReturn(Optional.empty());
        when(orderService.placeOrder(MEMBER_ID, 12L, 2, KEY)).thenReturn(OrderResult.created(response));

        OrderResult result = facade.placeOrder(MEMBER_ID, request, KEY);

        assertThat(result.created()).isTrue();
        assertThat(result.order()).isEqualTo(response);
        verify(orderService, times(1)).findReplay(MEMBER_ID, 12L, 2, KEY);
    }

    @Test
    @DisplayName("UNIQUE 충돌로 생성이 실패하면 별도로 기존 주문을 다시 조회해 200 응답(created=false)으로 돌려준다")
    void uniqueViolationFallsBackToReplay() {
        when(orderService.findReplay(MEMBER_ID, 12L, 2, KEY))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(OrderResult.replayed(response)));
        when(orderService.placeOrder(MEMBER_ID, 12L, 2, KEY)).thenThrow(new DataIntegrityViolationException("duplicate"));

        OrderResult result = facade.placeOrder(MEMBER_ID, request, KEY);

        assertThat(result.created()).isFalse();
        assertThat(result.order()).isEqualTo(response);
        verify(orderService, times(2)).findReplay(MEMBER_ID, 12L, 2, KEY);
    }

    @Test
    @DisplayName("UNIQUE 충돌 뒤 재조회에서 다른 내용이면 충돌 예외(409)가 그대로 올라간다")
    void uniqueViolationWithDifferentRequest() {
        when(orderService.findReplay(MEMBER_ID, 12L, 2, KEY))
                .thenReturn(Optional.empty())
                .thenThrow(new IdempotencyKeyConflictException());
        when(orderService.placeOrder(MEMBER_ID, 12L, 2, KEY)).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> facade.placeOrder(MEMBER_ID, request, KEY))
                .isInstanceOf(IdempotencyKeyConflictException.class);
    }

    @Test
    @DisplayName("키와 무관한 무결성 오류라면 기존 주문을 찾지 못하므로 원래 예외를 그대로 던진다")
    void unrelatedIntegrityViolationIsRethrown() {
        DataIntegrityViolationException original = new DataIntegrityViolationException("fk violation");
        when(orderService.findReplay(MEMBER_ID, 12L, 2, KEY)).thenReturn(Optional.empty());
        when(orderService.placeOrder(MEMBER_ID, 12L, 2, KEY)).thenThrow(original);

        assertThatThrownBy(() -> facade.placeOrder(MEMBER_ID, request, KEY)).isSameAs(original);
    }

    @Test
    @DisplayName("재고 부족 같은 업무 예외는 재조회 없이 그대로 올라가고, 같은 키로 다시 시도할 수 있다")
    void businessExceptionPropagates() {
        when(orderService.findReplay(MEMBER_ID, 12L, 2, KEY)).thenReturn(Optional.empty());
        when(orderService.placeOrder(MEMBER_ID, 12L, 2, KEY)).thenThrow(new InsufficientStockException("재고 부족"));

        assertThatThrownBy(() -> facade.placeOrder(MEMBER_ID, request, KEY))
                .isInstanceOf(InsufficientStockException.class);

        verify(orderService, times(1)).findReplay(MEMBER_ID, 12L, 2, KEY);
    }
}
