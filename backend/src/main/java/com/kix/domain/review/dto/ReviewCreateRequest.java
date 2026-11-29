package com.kix.domain.review.dto;

import com.kix.domain.review.entity.Review;
import com.kix.global.validation.VisibleText;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 내용은 보이는 글자가 있어야 한다. 유니코드 공백(EM SPACE, 전각 공백 등)만 있는 내용도 거부한다(도메인과 같은 기준). */
public record ReviewCreateRequest(
        @NotNull @Min(Review.MIN_RATING) @Max(Review.MAX_RATING) Integer rating,
        @NotNull
        @Pattern(regexp = VisibleText.REGEX, message = "내용은 보이는 글자가 있어야 합니다.")
        @Size(max = Review.MAX_CONTENT_LENGTH) String content) {
}
