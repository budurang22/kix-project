package com.kix.domain.review.exception;

/** 댓글 값이 규칙에 어긋날 때 도메인이 던진다. 처리되지 않은 예외(500)가 아니라 400으로 응답하도록 전용 예외로 둔다. */
public class InvalidReviewCommentException extends IllegalArgumentException {

    public InvalidReviewCommentException(String message) {
        super(message);
    }
}
