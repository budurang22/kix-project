package com.kix.domain.product.exception;

public class InvalidStockException extends RuntimeException {

    public InvalidStockException() {
        super("재고는 0 미만이 될 수 없습니다.");
    }
}
