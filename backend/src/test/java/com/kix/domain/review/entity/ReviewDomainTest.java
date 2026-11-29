package com.kix.domain.review.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kix.domain.member.entity.Member;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.review.exception.InvalidReviewException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** DB 없이 실행되는 리뷰 도메인 규칙 테스트. */
class ReviewDomainTest {

    private Review newReview() {
        Member member = new Member("review-domain@kix.com", "hashed", "작성자");
        Product product = new Product(new Brand("TEST"), "상품", 1000, null, null);
        return Review.create(member, product, 5, "좋아요");
    }

    @Test
    @DisplayName("내용 앞뒤 공백은 잘라서 저장한다")
    void createStripsContent() {
        Member member = new Member("review-domain2@kix.com", "hashed", "작성자");
        Product product = new Product(new Brand("TEST"), "상품", 1000, null, null);

        Review review = Review.create(member, product, 4, "  좋아요  ");

        assertThat(review.getContent()).isEqualTo("좋아요");
        assertThat(review.getRating()).isEqualTo(4);
    }

    @Test
    @DisplayName("보이지 않는 공백만 있는 내용은 InvalidReviewException이다 (IllegalArgumentException의 하위 타입)")
    void invisibleContentIsRejected() {
        Member member = new Member("review-domain3@kix.com", "hashed", "작성자");
        Product product = new Product(new Brand("TEST"), "상품", 1000, null, null);

        for (String invisible : new String[] {" ", "　", " ", "​", "", "   "}) {
            assertThatThrownBy(() -> Review.create(member, product, 5, invisible))
                    .isInstanceOf(InvalidReviewException.class)
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> Review.create(member, product, 5, null)).isInstanceOf(InvalidReviewException.class);
    }

    @Test
    @DisplayName("평점은 1~5, 내용은 1000자 이하여야 한다")
    void ratingAndLengthBounds() {
        Member member = new Member("review-domain4@kix.com", "hashed", "작성자");
        Product product = new Product(new Brand("TEST"), "상품", 1000, null, null);

        assertThatThrownBy(() -> Review.create(member, product, 0, "x")).isInstanceOf(InvalidReviewException.class);
        assertThatThrownBy(() -> Review.create(member, product, 6, "x")).isInstanceOf(InvalidReviewException.class);
        assertThatThrownBy(() -> Review.create(member, product, 5, "가".repeat(1001)))
                .isInstanceOf(InvalidReviewException.class);
        assertThat(Review.create(member, product, 1, "가".repeat(1000)).getContent()).hasSize(1000);
    }

    @Test
    @DisplayName("수정은 보낸 항목만 바꾸고, 잘못된 값이면 기존 값을 그대로 둔다")
    void updateKeepsOldValuesOnFailure() {
        Review review = newReview();

        review.update(3, null);
        assertThat(review.getRating()).isEqualTo(3);
        assertThat(review.getContent()).isEqualTo("좋아요");

        review.update(null, "바뀐 내용");
        assertThat(review.getContent()).isEqualTo("바뀐 내용");

        assertThatThrownBy(() -> review.update(null, " ")).isInstanceOf(InvalidReviewException.class);
        assertThatThrownBy(() -> review.update(9, null)).isInstanceOf(InvalidReviewException.class);
        assertThatThrownBy(() -> review.update(null, null)).isInstanceOf(InvalidReviewException.class);
        assertThat(review.getRating()).isEqualTo(3);
        assertThat(review.getContent()).isEqualTo("바뀐 내용");
    }
}
