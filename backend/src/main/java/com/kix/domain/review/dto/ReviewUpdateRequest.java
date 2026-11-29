package com.kix.domain.review.dto;

import com.kix.domain.review.entity.Review;
import com.kix.global.validation.VisibleText;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 바꿀 항목만 보낸다. 둘 다 없으면 400이다. 내용은 보내면 보이는 글자가 있어야 한다(도메인과 같은 기준). */
public record ReviewUpdateRequest(
        @Min(Review.MIN_RATING) @Max(Review.MAX_RATING) Integer rating,
        @Size(max = Review.MAX_CONTENT_LENGTH)
        @Pattern(regexp = VisibleText.REGEX, message = "내용은 보이는 글자가 있어야 합니다.") String content) {

    @AssertTrue(message = "수정할 평점 또는 내용이 필요합니다.")
    public boolean isAnyFieldPresent() {
        return rating != null || content != null;
    }
}
