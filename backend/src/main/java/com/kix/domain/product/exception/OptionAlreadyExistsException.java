package com.kix.domain.product.exception;

public class OptionAlreadyExistsException extends RuntimeException {

    public OptionAlreadyExistsException() {
        super("이 상품에 같은 사이즈의 옵션이 이미 있습니다.");
    }
}
