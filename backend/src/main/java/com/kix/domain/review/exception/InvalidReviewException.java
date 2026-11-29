package com.kix.domain.review.exception;

/**
 * 리뷰 값이 규칙에 어긋날 때 도메인이 던진다. 요청 검증을 우회했거나 검증 기준이 어긋난 경우에도
 * 처리되지 않은 예외(500)가 아니라 400으로 응답하도록 전용 예외로 둔다. 기존 호출부 호환을 위해 IllegalArgumentException을 상속한다.
 */
public class InvalidReviewException extends IllegalArgumentException {

    public InvalidReviewException(String message) {
        super(message);
    }
}
