package com.kix.domain.review.service;

import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.exception.ProductNotFoundException;
import com.kix.domain.product.repository.ProductRepository;
import com.kix.domain.review.dto.ReviewCreateRequest;
import com.kix.domain.review.dto.ReviewResponse;
import com.kix.domain.review.dto.ReviewUpdateRequest;
import com.kix.domain.review.entity.Review;
import com.kix.domain.review.exception.PurchaseRequiredException;
import com.kix.domain.review.exception.ReviewAlreadyExistsException;
import com.kix.domain.review.exception.ReviewForbiddenException;
import com.kix.domain.review.exception.ReviewNotFoundException;
import com.kix.domain.review.repository.ReviewRepository;
import com.kix.global.response.PageResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final MemberRepository memberRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            ProductRepository productRepository,
            MemberRepository memberRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.memberRepository = memberRepository;
    }

    /** 상품 하나당 한 회원이 리뷰 한 개. 구매(ORDERED 주문) 이력이 있는 회원만 쓸 수 있다. */
    @Transactional
    public ReviewResponse create(Long memberId, Long productId, ReviewCreateRequest request) {
        // 구매했다면 이후 판매 중지된 상품에도 리뷰를 쓸 수 있도록 삭제 여부만 확인한다
        Product product = productRepository.findById(productId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(ProductNotFoundException::new);

        if (!reviewRepository.hasPurchased(memberId, productId)) {
            throw new PurchaseRequiredException();
        }
        if (reviewRepository.existsByMemberIdAndProductId(memberId, productId)) {
            throw new ReviewAlreadyExistsException();
        }

        Member member = memberRepository.findById(memberId).orElseThrow();
        try {
            Review saved = reviewRepository.save(Review.create(member, product, request.rating(), request.content()));
            return ReviewResponse.from(saved, memberId);
        } catch (DataIntegrityViolationException e) {
            // 동시 요청이 UNIQUE(member_id, product_id)에 걸린 경우: 먼저 저장된 리뷰가 있으므로 중복이다
            throw new ReviewAlreadyExistsException();
        }
    }

    /** 공개 리뷰 목록. 판매 중이 아니거나 삭제된 상품은 없는 상품과 같이 404다. viewerMemberId가 null이면 mine은 모두 false다. */
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> getProductReviews(Long productId, Long viewerMemberId, Pageable pageable) {
        productRepository.findById(productId)
                .filter(Product::isOrderable)
                .orElseThrow(ProductNotFoundException::new);

        return PageResponse.from(reviewRepository.findByProduct(productId, pageable)
                .map(review -> ReviewResponse.from(review, viewerMemberId)));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> getMyReviews(Long memberId, Pageable pageable) {
        return PageResponse.from(reviewRepository.findByMember(memberId, pageable)
                .map(review -> ReviewResponse.from(review, memberId)));
    }

    @Transactional
    public ReviewResponse update(Long memberId, Long reviewId, ReviewUpdateRequest request) {
        Review review = findOwnedReview(memberId, reviewId);
        review.update(request.rating(), request.content());
        reviewRepository.flush();
        return ReviewResponse.from(review, memberId);
    }

    /** 리뷰 테이블에는 삭제 플래그 컬럼이 없어 물리 삭제한다. 삭제하면 같은 상품에 다시 쓸 수 있다. */
    @Transactional
    public void delete(Long memberId, Long reviewId) {
        reviewRepository.delete(findOwnedReview(memberId, reviewId));
    }

    private Review findOwnedReview(Long memberId, Long reviewId) {
        Review review = reviewRepository.findWithMemberById(reviewId).orElseThrow(ReviewNotFoundException::new);
        if (!review.isWrittenBy(memberId)) {
            throw new ReviewForbiddenException();
        }
        return review;
    }
}
