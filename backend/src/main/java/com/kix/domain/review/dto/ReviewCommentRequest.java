package com.kix.domain.review.dto;

import com.kix.domain.review.entity.ReviewComment;
import com.kix.global.validation.VisibleText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 작성·수정에 같이 쓴다. 내용은 보이는 글자가 있어야 한다(유니코드 공백만 있는 내용도 거부, 도메인과 같은 기준). */
public record ReviewCommentRequest(
        @NotNull
        @Pattern(regexp = VisibleText.REGEX, message = "내용은 보이는 글자가 있어야 합니다.")
        @Size(max = ReviewComment.MAX_CONTENT_LENGTH) String content) {
}
