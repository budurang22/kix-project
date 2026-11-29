package com.kix.domain.review.dto;

import com.kix.domain.review.entity.Review;

import java.time.LocalDateTime;

/** mine은 조회한 사람이 쓴 리뷰인지다. 토큰이 없으면 항상 false다. 이메일은 노출하지 않고 닉네임만 보여 준다. */
public record ReviewResponse(
        Long id,
        Long productId,
        String productName,
        String nickname,
        int rating,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean mine) {

    public static ReviewResponse from(Review review, Long viewerMemberId) {
        return new ReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getProduct().getName(),
                review.getMember().getNickname(),
                review.getRating(),
                review.getContent(),
                review.getCreatedAt(),
                review.getUpdatedAt(),
                viewerMemberId != null && review.isWrittenBy(viewerMemberId));
    }
}
