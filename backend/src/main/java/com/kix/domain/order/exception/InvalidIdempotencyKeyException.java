package com.kix.domain.order.exception;

public class InvalidIdempotencyKeyException extends RuntimeException {

    public InvalidIdempotencyKeyException() {
        super("Idempotency-Key 형식이 올바르지 않습니다. 영문·숫자·_·- 16~64자여야 합니다.");
    }
}
