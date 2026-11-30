package com.kix.domain.review.dto;

import com.kix.domain.review.entity.ReviewComment;

import java.time.LocalDateTime;

/** mine은 조회한 사람이 쓴 댓글인지다. 토큰이 없으면 항상 false다. 이메일은 노출하지 않고 닉네임만 보여 준다. */
public record ReviewCommentResponse(
        Long id,
        Long reviewId,
        String nickname,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean mine) {

    public static ReviewCommentResponse from(ReviewComment comment, Long viewerMemberId) {
        return new ReviewCommentResponse(
                comment.getId(),
                comment.getReview().getId(),
                comment.getMember().getNickname(),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt(),
                viewerMemberId != null && comment.isWrittenBy(viewerMemberId));
    }
}
