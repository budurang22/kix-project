package com.kix.domain.review.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 리뷰 업무 오류를 ProblemDetail의 code로 구분한다. 전역 핸들러와 별도 클래스로 두어 다른 기능과 충돌하지 않게 했다. */
@RestControllerAdvice
public class ReviewExceptionHandler {

    @ExceptionHandler(ReviewNotFoundException.class)
    public ProblemDetail handleNotFound(ReviewNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(ReviewForbiddenException.class)
    public ProblemDetail handleForbidden(ReviewForbiddenException e) {
        return problem(HttpStatus.FORBIDDEN, "REVIEW_FORBIDDEN", e.getMessage());
    }

    @ExceptionHandler(ReviewAlreadyExistsException.class)
    public ProblemDetail handleAlreadyExists(ReviewAlreadyExistsException e) {
        return problem(HttpStatus.CONFLICT, "REVIEW_ALREADY_EXISTS", e.getMessage());
    }

    @ExceptionHandler(PurchaseRequiredException.class)
    public ProblemDetail handlePurchaseRequired(PurchaseRequiredException e) {
        return problem(HttpStatus.FORBIDDEN, "PURCHASE_REQUIRED", e.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
