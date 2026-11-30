package com.kix.domain.review.controller;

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
import com.kix.domain.order.repository.OrderRepository;
import com.kix.domain.order.service.OrderService;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.domain.product.repository.ProductRepository;
import com.kix.domain.review.dto.ReviewCreateRequest;
import com.kix.domain.review.dto.ReviewUpdateRequest;
import com.kix.domain.review.exception.InvalidReviewException;
import com.kix.domain.review.repository.ReviewRepository;
import com.kix.domain.review.service.ReviewService;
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
 * 리뷰 API 통합 테스트. 요청마다 별도 트랜잭션으로 커밋되어야 하므로 @Transactional을 쓰지 않고,
 * 이 테스트가 만든 행만 정리한다 (개발용 시드 데이터는 건드리지 않는다).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductOptionRepository productOptionRepository;

    private Member buyerA;
    private Member buyerC;
    private Member nonBuyerB;
    private Brand brand;
    private Product product;
    private ProductOption option;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        buyerA = memberRepository.save(new Member("review-a-" + suffix + "@kix.com", "hashed", "구매자A"));
        buyerC = memberRepository.save(new Member("review-c-" + suffix + "@kix.com", "hashed", "구매자C"));
        nonBuyerB = memberRepository.save(new Member("review-b-" + suffix + "@kix.com", "hashed", "비구매자B"));
        brand = brandRepository.save(new Brand("TEST-REVIEW-" + suffix));
        product = productRepository.save(new Product(brand, "리뷰 대상 상품", 100000, null, null));
        option = productOptionRepository.save(new ProductOption(product, 270, 10));

        orderService.createOrder(buyerA.getId(), option.getId(), 1, "review-order-a-" + suffix + "-0123456789");
        orderService.createOrder(buyerC.getId(), option.getId(), 1, "review-order-c-" + suffix + "-0123456789");
    }

    @AfterEach
    void tearDown() {
        for (Member member : List.of(buyerA, buyerC, nonBuyerB)) {
            reviewRepository.deleteAll(reviewRepository.findAllByMemberId(member.getId()));
            orderRepository.deleteAll(orderRepository.findAllByMemberId(member.getId()));
        }
        productOptionRepository.deleteById(option.getId());
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
        for (Member member : List.of(buyerA, buyerC, nonBuyerB)) {
            memberRepository.deleteById(member.getId());
        }
    }

    @Test
    @DisplayName("구매한 회원은 리뷰를 쓸 수 있다 (201, 닉네임·평점·내용, mine=true)")
    void createReview() throws Exception {
        write(buyerA, 5, "정말 좋아요")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(product.getId()))
                .andExpect(jsonPath("$.nickname").value("구매자A"))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.content").value("정말 좋아요"))
                .andExpect(jsonPath("$.mine").value(true))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    @DisplayName("구매 이력이 없는 회원은 403 PURCHASE_REQUIRED이고 리뷰는 저장되지 않는다")
    void nonBuyerCannotWrite() throws Exception {
        write(nonBuyerB, 5, "써 볼게요")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PURCHASE_REQUIRED"));

        assertThatNoReviewsBy(nonBuyerB);
    }

    @Test
    @DisplayName("같은 상품에 두 번 쓰면 409 REVIEW_ALREADY_EXISTS이다 (상품당 1개)")
    void duplicateReview() throws Exception {
        write(buyerA, 5, "첫 리뷰").andExpect(status().isCreated());
        write(buyerA, 4, "두 번째").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_ALREADY_EXISTS"));
    }

    @Test
    @DisplayName("평점은 1~5, 내용은 비어 있지 않고 1000자 이하여야 한다 (400)")
    void validation() throws Exception {
        write(buyerA, 0, "평점 0").andExpect(status().isBadRequest());
        write(buyerA, 6, "평점 6").andExpect(status().isBadRequest());
        write(buyerA, 5, "   ").andExpect(status().isBadRequest());
        write(buyerA, 5, "가".repeat(1001)).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/products/{id}/reviews", product.getId())
                        .with(auth(buyerA)).contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"평점 없음\"}"))
                .andExpect(status().isBadRequest());

        assertThatNoReviewsBy(buyerA);

        write(buyerA, 1, "가".repeat(1000)).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("리뷰 목록은 공개이고 최신순이며, 토큰이 있을 때만 내 리뷰에 mine=true가 붙는다")
    void listReviews() throws Exception {
        write(buyerA, 5, "A의 리뷰").andExpect(status().isCreated());
        write(buyerC, 3, "C의 리뷰").andExpect(status().isCreated());

        mockMvc.perform(get("/api/products/{id}/reviews", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].nickname").value("구매자C"))
                .andExpect(jsonPath("$.content[1].nickname").value("구매자A"))
                .andExpect(jsonPath("$.content[0].mine").value(false))
                .andExpect(jsonPath("$.content[1].mine").value(false))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());
        mockMvc.perform(get("/api/products/{id}/reviews", product.getId()).with(auth(buyerA)))
                .andExpect(jsonPath("$.content[0].mine").value(false))
                .andExpect(jsonPath("$.content[1].mine").value(true));
        mockMvc.perform(get("/api/products/{id}/reviews", product.getId()).param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].nickname").value("구매자A"))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    @DisplayName("본인은 평점·내용을 따로 또는 함께 수정할 수 있고, 값이 하나도 없으면 400이다")
    void updateOwnReview() throws Exception {
        long reviewId = writeAndGetId(buyerA, 5, "처음 내용");

        patchReview("{\"rating\": 3}", reviewId, buyerA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(3))
                .andExpect(jsonPath("$.content").value("처음 내용"));
        patchReview("{\"content\": \"바뀐 내용\"}", reviewId, buyerA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(3))
                .andExpect(jsonPath("$.content").value("바뀐 내용"));
        patchReview("{\"rating\": 4, \"content\": \"둘 다\"}", reviewId, buyerA)
                .andExpect(jsonPath("$.rating").value(4))
                .andExpect(jsonPath("$.content").value("둘 다"));

        patchReview("{}", reviewId, buyerA).andExpect(status().isBadRequest());
        patchReview("{\"content\": \"   \"}", reviewId, buyerA).andExpect(status().isBadRequest());
        patchReview("{\"rating\": 9}", reviewId, buyerA).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("남의 리뷰를 수정하면 403 REVIEW_FORBIDDEN, 없는 리뷰는 404 REVIEW_NOT_FOUND이다")
    void updateOthersOrMissing() throws Exception {
        long reviewId = writeAndGetId(buyerA, 5, "A의 리뷰");

        patchReview("{\"rating\": 1}", reviewId, buyerC)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REVIEW_FORBIDDEN"));
        patchReview("{\"rating\": 1}", 999_999_999L, buyerA)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_FOUND"));

        mockMvc.perform(get("/api/members/me/reviews").with(auth(buyerA)))
                .andExpect(jsonPath("$.content[0].rating").value(5));
    }

    @Test
    @DisplayName("본인 리뷰 삭제는 204이고 남의 리뷰는 403, 지운 뒤에는 같은 상품에 다시 쓸 수 있다")
    void deleteReview() throws Exception {
        long reviewId = writeAndGetId(buyerA, 5, "지울 리뷰");

        mockMvc.perform(delete("/api/reviews/{id}", reviewId).with(auth(buyerC)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REVIEW_FORBIDDEN"));
        mockMvc.perform(get("/api/products/{id}/reviews", product.getId()))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(delete("/api/reviews/{id}", reviewId).with(auth(buyerA)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/products/{id}/reviews", product.getId()))
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(delete("/api/reviews/{id}", reviewId).with(auth(buyerA)))
                .andExpect(status().isNotFound());

        write(buyerA, 4, "다시 쓴 리뷰").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("내 리뷰 목록에는 내가 쓴 리뷰만 나온다")
    void myReviews() throws Exception {
        write(buyerA, 5, "A의 리뷰").andExpect(status().isCreated());
        write(buyerC, 2, "C의 리뷰").andExpect(status().isCreated());

        mockMvc.perform(get("/api/members/me/reviews").with(auth(buyerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].productName").value("리뷰 대상 상품"))
                .andExpect(jsonPath("$.content[0].mine").value(true));
        mockMvc.perform(get("/api/members/me/reviews").with(auth(nonBuyerB)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("토큰 없이 작성·수정·삭제·내 목록을 호출하면 401이다")
    void requiresAuth() throws Exception {
        mockMvc.perform(post("/api/products/{id}/reviews", product.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\": 5, \"content\": \"x\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/reviews/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\": 5}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/reviews/{id}", 1L)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/members/me/reviews")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("없는 상품에는 리뷰를 쓰거나 조회할 수 없다 (404)")
    void productNotFound() throws Exception {
        mockMvc.perform(post("/api/products/{id}/reviews", 999_999_999L)
                        .with(auth(buyerA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 5, \"content\": \"x\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/products/{id}/reviews", 999_999_999L)).andExpect(status().isNotFound());
    }

    /** 보이는 글자가 없는 입력: EM SPACE, 전각 공백, NBSP, 제로폭 공백, 그것들의 조합. */
    private static final List<String> INVISIBLE_ONLY =
            List.of("\u2003", "\u3000", "\u00A0", "\u200B", " \u2003\u3000\u00A0\u200B ");

    @Test
    @DisplayName("보이지 않는 공백만 있는 내용은 수정도 작성도 400 ProblemDetail이고 기존 내용은 그대로다 (PR #26 지적)")
    void invisibleWhitespaceIsRejected() throws Exception {
        long reviewId = writeAndGetId(buyerA, 5, "원래 내용");

        for (String invisible : INVISIBLE_ONLY) {
            patchReview("{\"content\": \"" + invisible + "\"}", reviewId, buyerA)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
            write(buyerC, 5, invisible)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
        // JSON 이스케이프(\\u2003)로 보낸 경우도 같다
        patchReview("{\"content\": \"\\u2003\"}", reviewId, buyerA).andExpect(status().isBadRequest());

        assertThatNoReviewsBy(buyerC);
        mockMvc.perform(get("/api/members/me/reviews").with(auth(buyerA)))
                .andExpect(jsonPath("$.content[0].content").value("원래 내용"));
    }

    @Test
    @DisplayName("글자 사이의 유니코드 공백과 이모지가 있는 정상 내용은 허용한다")
    void unicodeContentIsAllowed() throws Exception {
        write(buyerC, 4, "안녕\u3000하세요 😀")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("안녕\u3000하세요 😀"));
    }

    @Test
    @DisplayName("요청 검증을 우회해 서비스에 들어와도 도메인이 InvalidReviewException으로 막는다 (500이 되지 않도록 400 대상 예외)")
    void domainRejectsEvenIfValidationIsBypassed() throws Exception {
        long reviewId = writeAndGetId(buyerA, 5, "원래 내용");

        assertThatThrownBy(() -> reviewService.update(buyerA.getId(), reviewId, new ReviewUpdateRequest(null, "\u2003")))
                .isInstanceOf(InvalidReviewException.class);
        assertThatThrownBy(() -> reviewService.create(buyerC.getId(), product.getId(), new ReviewCreateRequest(5, "\u3000")))
                .isInstanceOf(InvalidReviewException.class);
        assertThatNoReviewsBy(buyerC);
    }

    private ResultActions write(Member who, int rating, String content) throws Exception {
        return mockMvc.perform(post("/api/products/{id}/reviews", product.getId())
                .with(auth(who))
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("{\"rating\": %d, \"content\": \"%s\"}", rating, content)));
    }

    private long writeAndGetId(Member who, int rating, String content) throws Exception {
        String body = write(who, rating, content).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions patchReview(String json, long reviewId, Member who) throws Exception {
        return mockMvc.perform(patch("/api/reviews/{id}", reviewId)
                .with(auth(who)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void assertThatNoReviewsBy(Member who) {
        if (!reviewRepository.findAllByMemberId(who.getId()).isEmpty()) {
            throw new AssertionError("리뷰가 저장되면 안 된다: " + who.getId());
        }
    }

    private RequestPostProcessor auth(Member who) {
        return jwt().jwt(j -> j.subject(String.valueOf(who.getId())).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
