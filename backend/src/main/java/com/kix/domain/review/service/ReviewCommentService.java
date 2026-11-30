package com.kix.domain.review.service;

import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.product.entity.Product;
import com.kix.domain.review.dto.ReviewCommentRequest;
import com.kix.domain.review.dto.ReviewCommentResponse;
import com.kix.domain.review.entity.Review;
import com.kix.domain.review.entity.ReviewComment;
import com.kix.domain.review.exception.ReviewCommentForbiddenException;
import com.kix.domain.review.exception.ReviewCommentNotFoundException;
import com.kix.domain.review.exception.ReviewNotFoundException;
import com.kix.domain.review.repository.ReviewCommentRepository;
import com.kix.domain.review.repository.ReviewRepository;
import com.kix.global.response.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewCommentService {

    private final ReviewCommentRepository commentRepository;
    private final ReviewRepository reviewRepository;
    private final MemberRepository memberRepository;

    public ReviewCommentService(
            ReviewCommentRepository commentRepository,
            ReviewRepository reviewRepository,
            MemberRepository memberRepository) {
        this.commentRepository = commentRepository;
        this.reviewRepository = reviewRepository;
        this.memberRepository = memberRepository;
    }

    /** 로그인한 회원 누구나 쓸 수 있다(구매 여부 무관). 공개되지 않은 상품의 리뷰는 없는 리뷰와 같이 404다. */
    @Transactional
    public ReviewCommentResponse create(Long memberId, Long reviewId, ReviewCommentRequest request) {
        Review review = findVisibleReview(reviewId);
        Member member = memberRepository.findById(memberId).orElseThrow();
        ReviewComment saved = commentRepository.save(ReviewComment.create(review, member, request.content()));
        return ReviewCommentResponse.from(saved, memberId);
    }

    /** 공개 목록. viewerMemberId가 null이면 mine은 모두 false다. */
    @Transactional(readOnly = true)
    public PageResponse<ReviewCommentResponse> getComments(Long reviewId, Long viewerMemberId, Pageable pageable) {
        findVisibleReview(reviewId);
        return PageResponse.from(commentRepository.findByReview(reviewId, pageable)
                .map(comment -> ReviewCommentResponse.from(comment, viewerMemberId)));
    }

    @Transactional
    public ReviewCommentResponse update(Long memberId, Long commentId, ReviewCommentRequest request) {
        ReviewComment comment = findOwnedComment(memberId, commentId);
        comment.changeContent(request.content());
        commentRepository.flush();
        return ReviewCommentResponse.from(comment, memberId);
    }

    /** 물리 삭제한다. */
    @Transactional
    public void delete(Long memberId, Long commentId) {
        commentRepository.delete(findOwnedComment(memberId, commentId));
    }

    private Review findVisibleReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId).orElseThrow(ReviewNotFoundException::new);
        Product product = review.getProduct();
        if (!product.isOrderable()) {
            throw new ReviewNotFoundException();
        }
        return review;
    }

    private ReviewComment findOwnedComment(Long memberId, Long commentId) {
        ReviewComment comment = commentRepository.findWithMemberById(commentId)
                .orElseThrow(ReviewCommentNotFoundException::new);
        if (!comment.isWrittenBy(memberId)) {
            throw new ReviewCommentForbiddenException();
        }
        return comment;
    }
}
