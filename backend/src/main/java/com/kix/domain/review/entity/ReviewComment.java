package com.kix.domain.review.entity;

import com.kix.domain.member.entity.Member;
import com.kix.domain.review.exception.InvalidReviewCommentException;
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
@Table(name = "review_comments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewComment {

    public static final int MAX_CONTENT_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id")
    private Review review;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Column(nullable = false, length = MAX_CONTENT_LENGTH)
    private String content;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static ReviewComment create(Review review, Member member, String content) {
        validateContent(content);

        ReviewComment comment = new ReviewComment();
        comment.review = review;
        comment.member = member;
        comment.content = content.strip();
        return comment;
    }

    public void changeContent(String content) {
        validateContent(content);
        this.content = content.strip();
    }

    public boolean isWrittenBy(Long memberId) {
        return member.getId().equals(memberId);
    }

    /** 요청 검증(@Pattern)과 같은 기준(VisibleText)을 쓴다. 유니코드 공백만 있는 내용도 걸러낸다. */
    private static void validateContent(String content) {
        if (!VisibleText.isPresent(content) || content.strip().length() > MAX_CONTENT_LENGTH) {
            throw new InvalidReviewCommentException("내용은 보이는 글자가 있어야 하고 500자 이하여야 합니다.");
        }
    }
}
