package com.kix.domain.review.exception;

public class PurchaseRequiredException extends RuntimeException {

    public PurchaseRequiredException() {
        super("이 상품을 구매한 회원만 리뷰를 작성할 수 있습니다.");
    }
}
