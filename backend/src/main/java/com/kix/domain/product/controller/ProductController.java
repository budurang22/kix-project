package com.kix.domain.product.controller;

import com.kix.domain.like.service.LikeInfo;
import com.kix.domain.like.service.LikeService;
import com.kix.domain.product.dto.ProductDetailResponse;
import com.kix.domain.product.dto.ProductListResponse;
import com.kix.domain.product.service.ProductService;
import com.kix.global.response.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final LikeService likeService;

    public ProductController(ProductService productService, LikeService likeService) {
        this.productService = productService;
        this.likeService = likeService;
    }

    @GetMapping
    public PageResponse<ProductListResponse> getProducts(
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        Pageable latestFirst = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));

        return productService.getProducts(brandId, keyword, latestFirst);
    }

    /** 공개 API라 토큰이 없어도 된다. 토큰이 있으면 내 좋아요 여부(liked)도 채우고, 없으면 liked는 false다. */
    @GetMapping("/{id}")
    public ProductDetailResponse getProduct(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        ProductDetailResponse detail = productService.getProduct(id);
        Long memberId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        LikeInfo likeInfo = likeService.getLikeInfo(id, memberId);
        return detail.withLikes(likeInfo.likeCount(), likeInfo.liked());
    }
}
