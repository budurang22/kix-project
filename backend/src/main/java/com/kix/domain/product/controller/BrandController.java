package com.kix.domain.product.controller;

import com.kix.domain.product.dto.BrandResponse;
import com.kix.domain.product.repository.BrandRepository;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 공개 브랜치 목록(상품 필터와 관리자 상품 등록 화면의 브랜드 선택용). */
@RestController
@RequestMapping("/api/brands")
public class BrandController {

    private final BrandRepository brandRepository;

    public BrandController(BrandRepository brandRepository) {
        this.brandRepository = brandRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<BrandResponse> getBrands() {
        return brandRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream().map(BrandResponse::from).toList();
    }
}
