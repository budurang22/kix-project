package com.kix.domain.review.dto;

import com.kix.domain.review.entity.Review;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
        @NotNull @Min(Review.MIN_RATING) @Max(Review.MAX_RATING) Integer rating,
        @NotBlank @Size(max = Review.MAX_CONTENT_LENGTH) String content) {
}
