package com.kix.domain.review.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductStatus;
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductRepository;
import com.kix.domain.review.dto.ReviewCommentRequest;
import com.kix.domain.review.entity.Review;
import com.kix.domain.review.exception.InvalidReviewCommentException;
import com.kix.domain.review.repository.ReviewCommentRepository;
import com.kix.domain.review.repository.ReviewRepository;
import com.kix.domain.review.service.ReviewCommentService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * 리뷰 댓글 API 통합 테스트. 요청마다 별도 트랜잭션으로 커밋되어야 하므로 @Transactional을 쓰지 않고,
 * 이 테스트가 만든 행만 정리한다 (개발용 시드 데이터는 건드리지 않는다).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReviewCommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReviewCommentService commentService;

    @Autowired
    private ReviewCommentRepository commentRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    private Member author;
    private Member commenterA;
    private Member commenterB;
    private Brand brand;
    private Product product;
    private Review review;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        author = memberRepository.save(new Member("cmt-author-" + suffix + "@kix.com", "hashed", "리뷰작성자"));
        commenterA = memberRepository.save(new Member("cmt-a-" + suffix + "@kix.com", "hashed", "댓글A"));
        commenterB = memberRepository.save(new Member("cmt-b-" + suffix + "@kix.com", "hashed", "댓글B"));
        brand = brandRepository.save(new Brand("TEST-COMMENT-" + suffix));
        product = productRepository.save(new Product(brand, "댓글 대상 상품", 100000, null, null));
        review = reviewRepository.save(Review.create(author, product, 5, "리뷰 내용"));
    }

    @AfterEach
    void tearDown() {
        for (Member member : List.of(author, commenterA, commenterB)) {
            commentRepository.deleteAll(commentRepository.findAllByMemberId(member.getId()));
        }
        reviewRepository.deleteAll(reviewRepository.findAllByMemberId(author.getId()));
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
        for (Member member : List.of(author, commenterA, commenterB)) {
            memberRepository.deleteById(member.getId());
        }
    }

    @Test
    @DisplayName("로그인한 회원은 구매 여부와 무관하게 댓글을 쓸 수 있다 (201, 닉네임·내용·mine=true, 이메일 비노출)")
    void createComment() throws Exception {
        write(commenterA, "저도 같은 생각이에요")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewId").value(review.getId()))
                .andExpect(jsonPath("$.nickname").value("댓글A"))
                .andExpect(jsonPath("$.content").value("저도 같은 생각이에요"))
                .andExpect(jsonPath("$.mine").value(true))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    @DisplayName("내용은 비어 있지 않고 500자 이하여야 한다 (400), 경계 500자는 허용한다")
    void validation() throws Exception {
        write(commenterA, "   ").andExpect(status().isBadRequest());
        write(commenterA, "가".repeat(501)).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/reviews/{id}/comments", review.getId())
                        .with(auth(commenterA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        assertThat(commentRepository.findAllByMemberId(commenterA.getId())).isEmpty();

        write(commenterA, "가".repeat(500)).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("댓글 목록은 공개이고 오래된 순이며, 토큰이 있을 때만 내 댓글에 mine=true가 붙는다")
    void listComments() throws Exception {
        write(commenterA, "첫 댓글").andExpect(status().isCreated());
        write(commenterB, "두 번째 댓글").andExpect(status().isCreated());

        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].content").value("첫 댓글"))
                .andExpect(jsonPath("$.content[1].content").value("두 번째 댓글"))
                .andExpect(jsonPath("$.content[0].mine").value(false))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()).with(auth(commenterB)))
                .andExpect(jsonPath("$.content[0].mine").value(false))
                .andExpect(jsonPath("$.content[1].mine").value(true));
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()).param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].content").value("두 번째 댓글"))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    @DisplayName("본인은 댓글을 수정할 수 있고, 남의 댓글은 403 COMMENT_FORBIDDEN, 없는 댓글은 404 COMMENT_NOT_FOUND이다")
    void updateComment() throws Exception {
        long commentId = writeAndGetId(commenterA, "처음 내용");

        patchComment("{\"content\": \"바뀐 내용\"}", commentId, commenterA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("바뀐 내용"));
        patchComment("{\"content\": \"남이 고침\"}", commentId, commenterB)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COMMENT_FORBIDDEN"));
        patchComment("{\"content\": \"없는 댓글\"}", 999_999_999L, commenterA)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
        patchComment("{\"content\": \"   \"}", commentId, commenterA).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()))
                .andExpect(jsonPath("$.content[0].content").value("바뀐 내용"));
    }

    @Test
    @DisplayName("본인 댓글 삭제는 204이고 남의 댓글은 403, 지운 댓글은 다시 지우면 404이다")
    void deleteComment() throws Exception {
        long commentId = writeAndGetId(commenterA, "지울 댓글");

        mockMvc.perform(delete("/api/comments/{id}", commentId).with(auth(commenterB)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COMMENT_FORBIDDEN"));
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(delete("/api/comments/{id}", commentId).with(auth(commenterA)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()))
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(delete("/api/comments/{id}", commentId).with(auth(commenterA)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("리뷰를 삭제하면 그 리뷰의 댓글도 함께 삭제된다 (ON DELETE CASCADE)")
    void deletingReviewDeletesComments() throws Exception {
        write(commenterA, "댓글 1").andExpect(status().isCreated());
        write(commenterB, "댓글 2").andExpect(status().isCreated());
        assertThat(commentRepository.countByReviewId(review.getId())).isEqualTo(2);

        mockMvc.perform(delete("/api/reviews/{id}", review.getId()).with(auth(author)))
                .andExpect(status().isNoContent());

        assertThat(commentRepository.countByReviewId(review.getId())).isZero();
    }

    @Test
    @DisplayName("없는 리뷰와 공개되지 않은(판매 중지) 상품의 리뷰에는 쓰거나 조회할 수 없다 (404 REVIEW_NOT_FOUND)")
    void reviewNotFoundOrHidden() throws Exception {
        mockMvc.perform(post("/api/reviews/{id}/comments", 999_999_999L)
                        .with(auth(commenterA)).contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"x\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_FOUND"));
        mockMvc.perform(get("/api/reviews/{id}/comments", 999_999_999L)).andExpect(status().isNotFound());

        product.changeStatus(ProductStatus.STOPPED);
        productRepository.save(product);

        write(commenterA, "숨겨진 상품").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_FOUND"));
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("토큰 없이 작성·수정·삭제를 호출하면 401이다 (목록 조회만 공개)")
    void requiresAuth() throws Exception {
        mockMvc.perform(post("/api/reviews/{id}/comments", review.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"x\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/comments/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"x\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/comments/{id}", 1L)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId())).andExpect(status().isOk());
    }

    /** 보이는 글자가 없는 입력: EM SPACE, 전각 공백, NBSP, 제로폭 공백, 그것들의 조합 (리뷰 PR #26 지적과 같은 유형). */
    private static final List<String> INVISIBLE_ONLY =
            List.of("\u2003", "\u3000", "\u00A0", "\u200B", " \u2003\u3000\u00A0\u200B ");

    @Test
    @DisplayName("보이지 않는 공백만 있는 내용은 작성도 수정도 400이고 기존 내용은 그대로다")
    void invisibleWhitespaceIsRejected() throws Exception {
        long commentId = writeAndGetId(commenterA, "원래 내용");

        for (String invisible : INVISIBLE_ONLY) {
            write(commenterB, invisible).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
            patchComment("{\"content\": \"" + invisible + "\"}", commentId, commenterA)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
        patchComment("{\"content\": \"\\u2003\"}", commentId, commenterA).andExpect(status().isBadRequest());

        assertThat(commentRepository.findAllByMemberId(commenterB.getId())).isEmpty();
        mockMvc.perform(get("/api/reviews/{id}/comments", review.getId()))
                .andExpect(jsonPath("$.content[0].content").value("원래 내용"));
    }

    @Test
    @DisplayName("글자 사이의 유니코드 공백과 이모지가 있는 정상 내용은 허용한다")
    void unicodeContentIsAllowed() throws Exception {
        write(commenterA, "안녕\u3000하세요 😀")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("안녕\u3000하세요 😀"));
    }

    @Test
    @DisplayName("요청 검증을 우회해 서비스에 들어와도 도메인이 InvalidReviewCommentException으로 막는다 (400 대상)")
    void domainRejectsEvenIfValidationIsBypassed() {
        assertThatThrownBy(() -> commentService.create(commenterA.getId(), review.getId(), new ReviewCommentRequest("\u2003")))
                .isInstanceOf(InvalidReviewCommentException.class);
        assertThat(commentRepository.findAllByMemberId(commenterA.getId())).isEmpty();
    }

    private ResultActions write(Member who, String content) throws Exception {
        return mockMvc.perform(post("/api/reviews/{id}/comments", review.getId())
                .with(auth(who))
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("{\"content\": \"%s\"}", content)));
    }

    private long writeAndGetId(Member who, String content) throws Exception {
        String body = write(who, content).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions patchComment(String json, long commentId, Member who) throws Exception {
        return mockMvc.perform(patch("/api/comments/{id}", commentId)
                .with(auth(who)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private RequestPostProcessor auth(Member who) {
        return jwt().jwt(j -> j.subject(String.valueOf(who.getId())).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
