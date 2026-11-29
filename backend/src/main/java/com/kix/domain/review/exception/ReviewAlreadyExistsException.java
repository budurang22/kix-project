package com.kix.domain.review.exception;

public class ReviewAlreadyExistsException extends RuntimeException {

    public ReviewAlreadyExistsException() {
        super("이미 이 상품에 리뷰를 작성했습니다. 기존 리뷰를 수정해 주세요.");
    }
}
