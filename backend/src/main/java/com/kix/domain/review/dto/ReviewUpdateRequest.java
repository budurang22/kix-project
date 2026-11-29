package com.kix.domain.review.dto;

import com.kix.domain.review.entity.Review;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 바꿀 항목만 보낸다. 둘 다 없으면 400이다. */
public record ReviewUpdateRequest(
        @Min(Review.MIN_RATING) @Max(Review.MAX_RATING) Integer rating,
        @Size(max = Review.MAX_CONTENT_LENGTH) @Pattern(regexp = "(?s).*\\S.*", message = "내용은 비어 있을 수 없습니다.") String content) {

    @AssertTrue(message = "수정할 평점 또는 내용이 필요합니다.")
    public boolean isAnyFieldPresent() {
        return rating != null || content != null;
    }
}
