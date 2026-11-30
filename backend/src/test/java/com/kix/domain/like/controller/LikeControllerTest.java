package com.kix.domain.like.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kix.domain.like.service.LikeService;
import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.domain.product.repository.ProductRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * 좋아요 API 통합 테스트. 요청마다 별도 트랜잭션으로 커밋되어야 하므로 @Transactional을 쓰지 않고,
 * 이 테스트가 만든 행만 정리한다 (개발용 시드 데이터는 건드리지 않는다).
 */
@SpringBootTest
@AutoConfigureMockMvc
class LikeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LikeService likeService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductOptionRepository productOptionRepository;

    private Member memberA;
    private Member memberB;
    private Brand brand;
    private Product product1;
    private Product product2;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        memberA = memberRepository.save(new Member("like-a-" + suffix + "@kix.com", "hashed", "회원A"));
        memberB = memberRepository.save(new Member("like-b-" + suffix + "@kix.com", "hashed", "회원B"));
        brand = brandRepository.save(new Brand("TEST-LIKE-" + suffix));
        product1 = productRepository.save(new Product(brand, "좋아요 대상 1", 100000, null, null));
        product2 = productRepository.save(new Product(brand, "좋아요 대상 2", 120000, null, null));
        productOptionRepository.save(new ProductOption(product1, 270, 3));
        productOptionRepository.save(new ProductOption(product2, 270, 0));
    }

    @AfterEach
    void tearDown() {
        for (Member member : List.of(memberA, memberB)) {
            for (Product product : List.of(product1, product2)) {
                likeService.unlike(member.getId(), product.getId());
            }
        }
        for (Product product : List.of(product1, product2)) {
            productOptionRepository.deleteAll(productOptionRepository.findByProductIdOrderBySizeMmAsc(product.getId()));
            productRepository.deleteById(product.getId());
        }
        brandRepository.deleteById(brand.getId());
        memberRepository.deleteById(memberA.getId());
        memberRepository.deleteById(memberB.getId());
    }

    @Test
    @DisplayName("같은 PUT을 반복해도 204이고 좋아요는 한 건만 남으며, 상세에 개수와 내 좋아요 여부가 나온다")
    void likeIsIdempotent() throws Exception {
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", product1.getId()).with(auth(memberA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(true));
        mockMvc.perform(get("/api/products/{id}", product1.getId()).with(auth(memberB)))
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(false));
        mockMvc.perform(get("/api/products/{id}", product1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(false));
    }

    @Test
    @DisplayName("여러 회원의 좋아요가 상세의 개수에 합산된다")
    void likeCountAggregates() throws Exception {
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId()).with(auth(memberB)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", product1.getId()))
                .andExpect(jsonPath("$.likeCount").value(2));
    }

    @Test
    @DisplayName("좋아요를 취소하고, 이미 취소한 상태에서 다시 취소해도 204이다")
    void unlikeIsIdempotent() throws Exception {
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", product1.getId()).with(auth(memberA)))
                .andExpect(jsonPath("$.likeCount").value(0))
                .andExpect(jsonPath("$.liked").value(false));
    }

    @Test
    @DisplayName("토큰 없이 좋아요 등록·취소·내 목록을 호출하면 401이다")
    void requiresAuth() throws Exception {
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/products/{id}/likes", product1.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/members/me/likes")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("없는 상품, 판매 중지 상품에는 좋아요를 등록할 수 없고(404), 없는 상품의 취소도 404이다")
    void unavailableProducts() throws Exception {
        ReflectionTestUtils.setField(product2, "status", ProductStatus.STOPPED);
        productRepository.save(product2);

        mockMvc.perform(put("/api/products/{id}/likes", product2.getId()).with(auth(memberA)))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/products/{id}/likes", 999_999_999L).with(auth(memberA)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/products/{id}/likes", 999_999_999L).with(auth(memberA)))
                .andExpect(status().isNotFound());
        // 판매가 중지된 상품의 기존 좋아요는 취소할 수 있다
        mockMvc.perform(delete("/api/products/{id}/likes", product2.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("상품 id가 숫자가 아니면 400이다")
    void invalidProductId() throws Exception {
        mockMvc.perform(put("/api/products/{id}/likes", "abc").with(auth(memberA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("내 좋아요 목록은 좋아요 최신순이고, 판매 중지가 된 상품은 빠지며, 다른 회원 것은 보이지 않는다")
    void myLikes() throws Exception {
        // 좋아요 시각(created_at)은 DATETIME이라 초 단위다. 같은 초에 누르면 시각이 같아져 순서가 상품 id로 정해지므로,
        // 시각 순서를 검증하려면 1초 이상 간격을 둔다. id가 더 큰 product2를 먼저, product1을 나중에 눌러
        // 결과가 id 순서가 아니라 좋아요 시각 순서(최신 먼저)임을 확인한다.
        mockMvc.perform(put("/api/products/{id}/likes", product2.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());
        Thread.sleep(1100);
        mockMvc.perform(put("/api/products/{id}/likes", product1.getId()).with(auth(memberA)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/members/me/likes").with(auth(memberA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(product1.getId()))
                .andExpect(jsonPath("$.content[0].soldOut").value(false))
                .andExpect(jsonPath("$.content[1].id").value(product2.getId()))
                .andExpect(jsonPath("$.content[1].soldOut").value(true));
        mockMvc.perform(get("/api/members/me/likes").with(auth(memberB)))
                .andExpect(jsonPath("$.totalElements").value(0));

        ReflectionTestUtils.setField(product1, "status", ProductStatus.STOPPED);
        productRepository.save(product1);

        mockMvc.perform(get("/api/members/me/likes").with(auth(memberA)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(product2.getId()));
    }

    private RequestPostProcessor auth(Member who) {
        return jwt().jwt(j -> j.subject(String.valueOf(who.getId())).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
