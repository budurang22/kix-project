package com.kix.domain.like.controller;

import com.kix.domain.like.service.LikeService;
import com.kix.domain.product.dto.ProductListResponse;
import com.kix.global.response.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class LikeController {

    private static final int MAX_PAGE_SIZE = 100;

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @PutMapping("/products/{productId}/likes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void like(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        likeService.like(Long.valueOf(jwt.getSubject()), productId);
    }

    @DeleteMapping("/products/{productId}/likes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlike(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        likeService.unlike(Long.valueOf(jwt.getSubject()), productId);
    }

    /** 좋아요 최신순. 정렬은 쿼리에 고정되어 있어 Pageable의 sort는 쓰지 않는다. */
    @GetMapping("/members/me/likes")
    public PageResponse<ProductListResponse> getMyLikes(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20) Pageable pageable) {
        Pageable page = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE));
        return likeService.getMyLikes(Long.valueOf(jwt.getSubject()), page);
    }
}
