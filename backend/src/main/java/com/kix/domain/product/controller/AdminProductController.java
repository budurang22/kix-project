package com.kix.domain.product.controller;

import com.kix.domain.product.dto.AdminOptionRequest;
import com.kix.domain.product.dto.AdminOptionUpdateRequest;
import com.kix.domain.product.dto.AdminProductCreateRequest;
import com.kix.domain.product.dto.AdminProductListItem;
import com.kix.domain.product.dto.AdminProductResponse;
import com.kix.domain.product.dto.AdminProductUpdateRequest;
import com.kix.domain.product.dto.ProductOptionResponse;
import com.kix.domain.product.entity.ProductStatus;
import com.kix.domain.product.service.AdminProductService;
import com.kix.global.response.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 상품 관리. 쓰기는 명세의 경로(/api/products...)를, 판매 중지 상품까지 보는 조회는 /api/admin/** 를 쓴다.
 * 권한(ADMIN)은 SecurityConfig에서 경로별로 검사한다.
 */
@RestController
@RequestMapping("/api")
public class AdminProductController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AdminProductService adminProductService;

    public AdminProductController(AdminProductService adminProductService) {
        this.adminProductService = adminProductService;
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminProductResponse create(@Valid @RequestBody AdminProductCreateRequest request) {
        return adminProductService.create(request);
    }

    @PatchMapping("/products/{id}")
    public AdminProductResponse update(@PathVariable Long id, @Valid @RequestBody AdminProductUpdateRequest request) {
        return adminProductService.update(id, request);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        adminProductService.delete(id);
    }

    @PostMapping("/products/{id}/options")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductOptionResponse addOption(@PathVariable Long id, @Valid @RequestBody AdminOptionRequest request) {
        return adminProductService.addOption(id, request);
    }

    @PatchMapping("/products/{id}/options/{optionId}")
    public ProductOptionResponse updateOption(
            @PathVariable Long id,
            @PathVariable Long optionId,
            @Valid @RequestBody AdminOptionUpdateRequest request) {
        return adminProductService.updateOption(id, optionId, request);
    }

    /** 판매 중지 상품을 포함한 목록(삭제된 상품 제외), 최신순 고정. status로 ON_SALE/STOPPED만 볼 수도 있다. */
    @GetMapping("/admin/products")
    public PageResponse<AdminProductListItem> getProducts(
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        Pageable latestFirst = PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "id"));
        return adminProductService.getProducts(brandId, status, keyword, latestFirst);
    }

    @GetMapping("/admin/products/{id}")
    public AdminProductResponse getProduct(@PathVariable Long id) {
        return adminProductService.getProduct(id);
    }
}
