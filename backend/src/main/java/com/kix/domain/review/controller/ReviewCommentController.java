package com.kix.domain.review.controller;

import com.kix.domain.review.dto.ReviewCommentRequest;
import com.kix.domain.review.dto.ReviewCommentResponse;
import com.kix.domain.review.service.ReviewCommentService;
import com.kix.global.response.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ReviewCommentController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ReviewCommentService commentService;

    public ReviewCommentController(ReviewCommentService commentService) {
        this.commentService = commentService;
    }

    /** 공개 API라 토큰이 없어도 된다. 토큰이 있으면 내 댓글에 mine=true가 붙는다. 오래된 순 고정. */
    @GetMapping("/reviews/{reviewId}/comments")
    public PageResponse<ReviewCommentResponse> getComments(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20) Pageable pageable) {
        Long viewerId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        return commentService.getComments(reviewId, viewerId, limit(pageable));
    }

    @PostMapping("/reviews/{reviewId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewCommentResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewCommentRequest request) {
        return commentService.create(Long.valueOf(jwt.getSubject()), reviewId, request);
    }

    @PatchMapping("/comments/{commentId}")
    public ReviewCommentResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long commentId,
            @Valid @RequestBody ReviewCommentRequest request) {
        return commentService.update(Long.valueOf(jwt.getSubject()), commentId, request);
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long commentId) {
        commentService.delete(Long.valueOf(jwt.getSubject()), commentId);
    }

    /** 정렬은 쿼리에 고정(오래된 순)이라 sort는 쓰지 않고, 페이지 크기는 최대 100으로 제한한다. */
    private Pageable limit(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE));
    }
}
