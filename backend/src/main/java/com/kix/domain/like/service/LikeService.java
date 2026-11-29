package com.kix.domain.like.service;

import com.kix.domain.like.entity.ProductLike;
import com.kix.domain.like.repository.ProductLikeRepository;
import com.kix.domain.product.dto.ProductListResponse;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.exception.ProductNotFoundException;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.domain.product.repository.ProductRepository;
import com.kix.global.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LikeService {

    private final ProductLikeRepository productLikeRepository;
    private final ProductRepository productRepository;
    private final ProductOptionRepository productOptionRepository;

    public LikeService(
            ProductLikeRepository productLikeRepository,
            ProductRepository productRepository,
            ProductOptionRepository productOptionRepository) {
        this.productLikeRepository = productLikeRepository;
        this.productRepository = productRepository;
        this.productOptionRepository = productOptionRepository;
    }

    /** 좋아요 등록. 이미 눌렀어도 성공이다(멱등). 판매 중이 아니거나 삭제된 상품은 없는 상품으로 취급한다. */
    @Transactional
    public void like(Long memberId, Long productId) {
        productRepository.findById(productId)
                .filter(Product::isOrderable)
                .orElseThrow(ProductNotFoundException::new);
        productLikeRepository.insertIgnore(memberId, productId);
    }

    /** 좋아요 취소. 이미 취소한 상태여도 성공이다(멱등). 판매가 중지된 상품의 좋아요도 취소할 수 있다. */
    @Transactional
    public void unlike(Long memberId, Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException();
        }
        productLikeRepository.deleteLike(memberId, productId);
    }

    @Transactional(readOnly = true)
    public LikeInfo getLikeInfo(Long productId, Long memberId) {
        long likeCount = productLikeRepository.countByProductId(productId);
        boolean liked = memberId != null && productLikeRepository.existsByMemberIdAndProductId(memberId, productId);
        return new LikeInfo(likeCount, liked);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductListResponse> getMyLikes(Long memberId, Pageable pageable) {
        Page<ProductLike> likes = productLikeRepository.findMyLikes(memberId, pageable);

        List<Long> productIds = likes.getContent().stream().map(ProductLike::getProductId).toList();
        Map<Long, List<ProductOption>> optionsByProductId = productIds.isEmpty()
                ? Map.of()
                : productOptionRepository.findByProductIdIn(productIds).stream()
                        .collect(Collectors.groupingBy(option -> option.getProduct().getId()));

        return PageResponse.from(likes.map(like -> ProductListResponse.from(
                like.getProduct(),
                isSoldOut(optionsByProductId.getOrDefault(like.getProductId(), List.of())))));
    }

    private boolean isSoldOut(List<ProductOption> options) {
        return options.stream().noneMatch(option -> option.getStock() > 0);
    }
}
