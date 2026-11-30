package com.kix.domain.review.exception;

public class ReviewForbiddenException extends RuntimeException {

    public ReviewForbiddenException() {
        super("본인이 작성한 리뷰만 수정·삭제할 수 있습니다.");
    }
}
