package com.kix.global.exception;

import com.kix.domain.member.exception.DuplicateEmailException;
import com.kix.domain.member.exception.InvalidCredentialsException;
import com.kix.domain.order.exception.IdempotencyKeyConflictException;
import com.kix.domain.order.exception.InvalidIdempotencyKeyException;
import com.kix.domain.order.exception.OrderNotFoundException;
import com.kix.domain.product.exception.InsufficientStockException;
import com.kix.domain.product.exception.ProductNotAvailableException;
import com.kix.domain.product.exception.ProductNotFoundException;
import com.kix.domain.product.exception.ProductOptionNotFoundException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateEmailException.class)
    public ProblemDetail handleDuplicationEmail(DuplicateEmailException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다.");
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "요청 파라미터 형식이 올바르지 않습니다.");
    }

    // ---- 주문 (업무 오류는 code 속성으로 구분한다)

    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail handleInsufficientStock(InsufficientStockException e) {
        // NOTE: 예외 메시지에는 재고 수량이 들어 있어 응답에는 쓰지 않는다
        return problem(HttpStatus.CONFLICT, "OUT_OF_STOCK", "재고가 부족합니다.");
    }

    @ExceptionHandler(ProductNotAvailableException.class)
    public ProblemDetail handleProductNotAvailable(ProductNotAvailableException e) {
        return problem(HttpStatus.CONFLICT, "PRODUCT_NOT_AVAILABLE", e.getMessage());
    }

    @ExceptionHandler(IdempotencyKeyConflictException.class)
    public ProblemDetail handleIdempotencyKeyConflict(IdempotencyKeyConflictException e) {
        return problem(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_CONFLICT", e.getMessage());
    }

    @ExceptionHandler(ProductOptionNotFoundException.class)
    public ProblemDetail handleProductOptionNotFound(ProductOptionNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "PRODUCT_OPTION_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ProblemDetail handleOrderNotFound(OrderNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(InvalidIdempotencyKeyException.class)
    public ProblemDetail handleInvalidIdempotencyKey(InvalidIdempotencyKeyException e) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY", e.getMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail handleMissingHeader(MissingRequestHeaderException e) {
        return problem(HttpStatus.BAD_REQUEST, "MISSING_HEADER", e.getHeaderName() + " 헤더가 필요합니다.");
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ProblemDetail handleLockFailure(PessimisticLockingFailureException e) {
        // 락 대기 시간 초과·교착 상태: 재고는 변하지 않았으므로 같은 키로 다시 시도해도 된다
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "ORDER_LOCK_TIMEOUT", "주문이 몰려 처리하지 못했습니다. 잠시 후 같은 키로 다시 시도해 주세요.");
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
