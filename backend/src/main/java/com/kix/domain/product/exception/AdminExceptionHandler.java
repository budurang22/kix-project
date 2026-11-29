package com.kix.domain.product.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 관리자 상품 관리의 업무 오류를 ProblemDetail의 code로 구분한다. 전역 핸들러와 별도 클래스로 두어 다른 기능과 충돌하지 않게 했다. */
@RestControllerAdvice
public class AdminExceptionHandler {

    @ExceptionHandler(BrandNotFoundException.class)
    public ProblemDetail handleBrandNotFound(BrandNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(OptionAlreadyExistsException.class)
    public ProblemDetail handleOptionAlreadyExists(OptionAlreadyExistsException e) {
        return problem(HttpStatus.CONFLICT, "OPTION_ALREADY_EXISTS", e.getMessage());
    }

    @ExceptionHandler(InvalidStockException.class)
    public ProblemDetail handleInvalidStock(InvalidStockException e) {
        return problem(HttpStatus.CONFLICT, "STOCK_CANNOT_BE_NEGATIVE", e.getMessage());
    }

    /** 요청 검증을 통과했더라도 도메인 규칙에 어긋나면 처리되지 않은 예외(500)가 아니라 400으로 응답한다. */
    @ExceptionHandler(InvalidProductRequestException.class)
    public ProblemDetail handleInvalidProductRequest(InvalidProductRequestException e) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_PRODUCT_REQUEST", e.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
