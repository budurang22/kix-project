package com.kix.domain.review.entity;

import com.kix.domain.member.entity.Member;
import com.kix.domain.product.entity.Product;
import com.kix.domain.review.exception.InvalidReviewException;
import com.kix.global.validation.VisibleText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "reviews")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    public static final int MIN_RATING = 1;
    public static final int MAX_RATING = 5;
    public static final int MAX_CONTENT_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private int rating;

    @Column(nullable = false, length = MAX_CONTENT_LENGTH)
    private String content;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static Review create(Member member, Product product, int rating, String content) {
        validateRating(rating);
        validateContent(content);

        Review review = new Review();
        review.member = member;
        review.product = product;
        review.rating = rating;
        review.content = content.strip();
        return review;
    }

    /** 바꿀 값만 넘긴다(null이면 그대로 둔다). */
    public void update(Integer rating, String content) {
        if (rating == null && content == null) {
            throw new InvalidReviewException("수정할 평점 또는 내용이 필요합니다.");
        }
        if (rating != null) {
            validateRating(rating);
            this.rating = rating;
        }
        if (content != null) {
            validateContent(content);
            this.content = content.strip();
        }
    }

    public boolean isWrittenBy(Long memberId) {
        return member.getId().equals(memberId);
    }

    private static void validateRating(int rating) {
        if (rating < MIN_RATING || rating > MAX_RATING) {
            throw new InvalidReviewException("평점은 1~5여야 합니다.");
        }
    }

    /** 요청 검증(@Pattern)과 같은 기준(VisibleText)을 쓴다. 유니코드 공백만 있는 내용도 걸러낸다. */
    private static void validateContent(String content) {
        if (!VisibleText.isPresent(content) || content.strip().length() > MAX_CONTENT_LENGTH) {
            throw new InvalidReviewException("내용은 보이는 글자가 있어야 하고 1000자 이하여야 합니다.");
        }
    }
}
