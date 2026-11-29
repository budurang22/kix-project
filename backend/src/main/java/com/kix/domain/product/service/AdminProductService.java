package com.kix.domain.product.service;

import com.kix.domain.product.dto.AdminOptionRequest;
import com.kix.domain.product.dto.AdminOptionUpdateRequest;
import com.kix.domain.product.dto.AdminProductCreateRequest;
import com.kix.domain.product.dto.AdminProductListItem;
import com.kix.domain.product.dto.AdminProductResponse;
import com.kix.domain.product.dto.AdminProductUpdateRequest;
import com.kix.domain.product.dto.ProductOptionResponse;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;
import com.kix.domain.product.exception.BrandNotFoundException;
import com.kix.domain.product.exception.OptionAlreadyExistsException;
import com.kix.domain.product.exception.ProductNotFoundException;
import com.kix.domain.product.exception.ProductOptionNotFoundException;
import com.kix.domain.product.repository.AdminProductRepository;
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.global.response.PageResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 관리자 상품 관리. 상품은 논리 삭제만 하고(주문 이력 보존), 옵션은 삭제하지 않는다(재고를 0으로 둔다).
 * 재고 변경은 주문과 같은 옵션 행 락(PESSIMISTIC_WRITE)을 잡아 서로 경쟁해도 정합성을 지킨다.
 */
@Service
public class AdminProductService {

    private final AdminProductRepository adminProductRepository;
    private final ProductOptionRepository productOptionRepository;
    private final BrandRepository brandRepository;

    public AdminProductService(
            AdminProductRepository adminProductRepository,
            ProductOptionRepository productOptionRepository,
            BrandRepository brandRepository) {
        this.adminProductRepository = adminProductRepository;
        this.productOptionRepository = productOptionRepository;
        this.brandRepository = brandRepository;
    }

    @Transactional
    public AdminProductResponse create(AdminProductCreateRequest request) {
        Brand brand = brandRepository.findById(request.brandId()).orElseThrow(BrandNotFoundException::new);

        // 요청 검증을 우회해 들어와도 빈 이름·잘못된 가격의 상품이 저장되지 않도록 도메인 규칙을 한 번 더 확인한다
        Product.requireValidName(request.name());
        Product.requireValidPrice(request.price());

        Product product = new Product(
                brand, request.name().strip(), request.price(), blankToNull(request.description()), blankToNull(request.imageUrl()));
        if (request.status() != null) {
            product.changeStatus(request.status());
        }
        adminProductRepository.save(product);

        if (request.options() != null) {
            for (AdminOptionRequest option : request.options()) {
                productOptionRepository.save(new ProductOption(product, option.sizeMm(), option.stock()));
            }
        }
        return AdminProductResponse.from(product, optionsOf(product.getId()));
    }

    @Transactional(readOnly = true)
    public AdminProductResponse getProduct(Long id) {
        Product product = findProduct(id);
        return AdminProductResponse.from(product, optionsOf(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminProductListItem> getProducts(Long brandId, ProductStatus status, String keyword, Pageable pageable) {
        String searchKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Page<Product> products = adminProductRepository.search(brandId, status, searchKeyword, pageable);

        List<Long> productIds = products.getContent().stream().map(Product::getId).toList();
        Map<Long, List<ProductOption>> optionsByProductId = productIds.isEmpty()
                ? Map.of()
                : productOptionRepository.findByProductIdIn(productIds).stream()
                        .collect(Collectors.groupingBy(option -> option.getProduct().getId()));

        return PageResponse.from(products.map(product ->
                AdminProductListItem.from(product, optionsByProductId.getOrDefault(product.getId(), List.of()))));
    }

    @Transactional
    public AdminProductResponse update(Long id, AdminProductUpdateRequest request) {
        Product product = findProduct(id);
        if (request.brandId() != null) {
            product.changeBrand(brandRepository.findById(request.brandId()).orElseThrow(BrandNotFoundException::new));
        }
        product.update(request.name(), request.price(), request.description(), request.imageUrl());
        if (request.status() != null) {
            product.changeStatus(request.status());
        }
        adminProductRepository.flush();
        return AdminProductResponse.from(product, optionsOf(id));
    }

    /** 논리 삭제. 이미 삭제된 상품은 없는 상품과 같이 404다. 주문·리뷰·좋아요 이력은 그대로 남는다. */
    @Transactional
    public void delete(Long id) {
        findProduct(id).markDeleted();
    }

    @Transactional
    public ProductOptionResponse addOption(Long productId, AdminOptionRequest request) {
        Product product = findProduct(productId);
        if (productOptionRepository.existsByProductIdAndSizeMm(productId, request.sizeMm())) {
            throw new OptionAlreadyExistsException();
        }
        try {
            ProductOption option = productOptionRepository.saveAndFlush(
                    new ProductOption(product, request.sizeMm(), request.stock()));
            return ProductOptionResponse.from(option);
        } catch (DataIntegrityViolationException e) {
            // 동시 요청이 UNIQUE(product_id, size_mm)에 걸린 경우
            throw new OptionAlreadyExistsException();
        }
    }

    /** 옵션 행을 잠근 뒤 수정한다. 주문(재고 차감)과 같은 락이라 동시에 일어나도 판매 수량이 사라지지 않는다. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProductOptionResponse updateOption(Long productId, Long optionId, AdminOptionUpdateRequest request) {
        ProductOption option = productOptionRepository.findByIdForUpdate(optionId)
                .orElseThrow(ProductOptionNotFoundException::new);
        if (!option.getProduct().getId().equals(productId)) {
            throw new ProductOptionNotFoundException();
        }
        findProduct(productId);

        if (request.sizeMm() != null && request.sizeMm() != option.getSizeMm()) {
            if (productOptionRepository.existsByProductIdAndSizeMmAndIdNot(productId, request.sizeMm(), optionId)) {
                throw new OptionAlreadyExistsException();
            }
            option.changeSize(request.sizeMm());
        }
        if (request.stock() != null) {
            option.changeStock(request.stock());
        }
        if (request.stockDelta() != null) {
            option.adjustStock(request.stockDelta());
        }
        try {
            productOptionRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new OptionAlreadyExistsException();
        }
        return ProductOptionResponse.from(option);
    }

    private Product findProduct(Long id) {
        return adminProductRepository.findByIdAndDeletedFalse(id).orElseThrow(ProductNotFoundException::new);
    }

    private List<ProductOption> optionsOf(Long productId) {
        return productOptionRepository.findByProductIdOrderBySizeMmAsc(productId);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
