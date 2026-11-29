package com.kix.domain.review.controller;

import com.kix.domain.review.dto.ReviewCreateRequest;
import com.kix.domain.review.dto.ReviewResponse;
import com.kix.domain.review.dto.ReviewUpdateRequest;
import com.kix.domain.review.service.ReviewService;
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
public class ReviewController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** 공개 API라 토큰이 없어도 된다. 토큰이 있으면 내 리뷰에 mine=true가 붙는다. 최신순 고정. */
    @GetMapping("/products/{productId}/reviews")
    public PageResponse<ReviewResponse> getProductReviews(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20) Pageable pageable) {
        Long viewerId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        return reviewService.getProductReviews(productId, viewerId, limit(pageable));
    }

    @PostMapping("/products/{productId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long productId,
            @Valid @RequestBody ReviewCreateRequest request) {
        return reviewService.create(Long.valueOf(jwt.getSubject()), productId, request);
    }

    @PatchMapping("/reviews/{reviewId}")
    public ReviewResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewUpdateRequest request) {
        return reviewService.update(Long.valueOf(jwt.getSubject()), reviewId, request);
    }

    @DeleteMapping("/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long reviewId) {
        reviewService.delete(Long.valueOf(jwt.getSubject()), reviewId);
    }

    @GetMapping("/members/me/reviews")
    public PageResponse<ReviewResponse> getMyReviews(
            @AuthenticationPrincipal Jwt jwt, @PageableDefault(size = 20) Pageable pageable) {
        return reviewService.getMyReviews(Long.valueOf(jwt.getSubject()), limit(pageable));
    }

    /** 정렬은 쿼리에 고정(최신순)이라 sort는 쓰지 않고, 페이지 크기는 최대 100으로 제한한다. */
    private Pageable limit(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE));
    }
}
