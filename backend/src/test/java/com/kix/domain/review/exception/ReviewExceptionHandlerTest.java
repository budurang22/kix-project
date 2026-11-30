package com.kix.domain.review.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

/** DB 없이 실행되는 예외 핸들러 테스트. */
class ReviewExceptionHandlerTest {

    private final ReviewExceptionHandler handler = new ReviewExceptionHandler();

    @Test
    @DisplayName("InvalidReviewException은 500이 아니라 400과 code=INVALID_REVIEW로 응답한다")
    void invalidReviewIsBadRequest() {
        ProblemDetail problem = handler.handleInvalidReview(new InvalidReviewException("내용이 올바르지 않습니다."));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("내용이 올바르지 않습니다.");
        assertThat(problem.getProperties()).containsEntry("code", "INVALID_REVIEW");
    }
}
