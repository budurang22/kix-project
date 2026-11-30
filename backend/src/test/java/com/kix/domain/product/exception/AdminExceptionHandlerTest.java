package com.kix.domain.product.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

/** DB 없이 실행되는 관리자 예외 핸들러 테스트. */
class AdminExceptionHandlerTest {

    private final AdminExceptionHandler handler = new AdminExceptionHandler();

    @Test
    @DisplayName("InvalidProductRequestException은 500이 아니라 400과 code=INVALID_PRODUCT_REQUEST로 응답한다")
    void invalidProductRequestIsBadRequest() {
        ProblemDetail problem = handler.handleInvalidProductRequest(new InvalidProductRequestException("상품명이 올바르지 않습니다."));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("상품명이 올바르지 않습니다.");
        assertThat(problem.getProperties()).containsEntry("code", "INVALID_PRODUCT_REQUEST");
    }
}
