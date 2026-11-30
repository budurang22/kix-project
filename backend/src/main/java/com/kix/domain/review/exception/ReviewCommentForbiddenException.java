package com.kix.domain.review.exception;

public class ReviewCommentForbiddenException extends RuntimeException {

    public ReviewCommentForbiddenException() {
        super("본인이 작성한 댓글만 수정·삭제할 수 있습니다.");
    }
}
