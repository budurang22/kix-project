package com.kix.domain.review.exception;

public class ReviewCommentNotFoundException extends RuntimeException {

    public ReviewCommentNotFoundException() {
        super("댓글을 찾을 수 없습니다.");
    }
}
