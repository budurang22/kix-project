package com.kix.domain.order.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.order.repository.OrderRepository;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.domain.product.repository.ProductRepository;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * 주문 API 통합 테스트. 요청마다 별도 트랜잭션으로 커밋되어야 하므로 @Transactional을 쓰지 않고,
 * 이 테스트가 만든 행만 id로 정리한다 (개발용 시드 데이터는 건드리지 않는다).
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

    private static final String KEY = "order-api-key-0000000001";
    private static final String KEY_2 = "order-api-key-0000000002";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductOptionRepository productOptionRepository;

    private Member member;
    private Member other;
    private Brand brand;
    private Product product;
    private ProductOption option;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        member = memberRepository.save(new Member("order-api-" + suffix + "@kix.com", "hashed", "주문자"));
        other = memberRepository.save(new Member("order-api-other-" + suffix + "@kix.com", "hashed", "타인"));
        brand = brandRepository.save(new Brand("TEST-ORDER-API-" + suffix));
        product = productRepository.save(new Product(brand, "덩크 로우", 139000, null, null));
        option = productOptionRepository.save(new ProductOption(product, 270, 3));
    }

    @AfterEach
    void tearDown() {
        orderRepository.deleteAll(orderRepository.findAllByMemberId(member.getId()));
        orderRepository.deleteAll(orderRepository.findAllByMemberId(other.getId()));
        productOptionRepository.deleteById(option.getId());
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
        memberRepository.deleteById(member.getId());
        memberRepository.deleteById(other.getId());
    }

    @Test
    @DisplayName("최초 주문은 201이고 서버가 단가·총액을 계산하며 재고가 차감된다")
    void createOrder() throws Exception {
        order(member, KEY, option.getId(), 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productOptionId").value(option.getId()))
                .andExpect(jsonPath("$.productName").value("덩크 로우"))
                .andExpect(jsonPath("$.sizeMm").value(270))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.unitPrice").value(139000))
                .andExpect(jsonPath("$.totalPrice").value(278000))
                .andExpect(jsonPath("$.status").value("ORDERED"));

        assertThat(stock()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 키·같은 내용으로 다시 보내면 200과 기존 주문이 오고 재고는 다시 차감되지 않는다")
    void replaySameRequest() throws Exception {
        String first = order(member, KEY, option.getId(), 2)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        order(member, KEY, option.getId(), 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(((Number) JsonPath.read(first, "$.id")).intValue()))
                .andExpect(jsonPath("$.orderNumber").value((String) JsonPath.read(first, "$.orderNumber")));

        assertThat(stock()).isEqualTo(1);
        assertThat(orderRepository.findAllByMemberId(member.getId())).hasSize(1);
    }

    @Test
    @DisplayName("재고가 1개 남은 상태에서 같은 요청을 다시 보내도 재고 부족이 아니라 기존 주문을 돌려준다")
    void replayAfterStockExhausted() throws Exception {
        order(member, KEY, option.getId(), 3).andExpect(status().isCreated());
        assertThat(stock()).isZero();

        order(member, KEY, option.getId(), 3).andExpect(status().isOk());
        assertThat(orderRepository.findAllByMemberId(member.getId())).hasSize(1);
    }

    @Test
    @DisplayName("같은 키에 다른 수량이면 409 IDEMPOTENCY_KEY_CONFLICT이고 재고는 그대로다")
    void sameKeyDifferentQuantity() throws Exception {
        order(member, KEY, option.getId(), 1).andExpect(status().isCreated());

        order(member, KEY, option.getId(), 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_CONFLICT"));

        assertThat(stock()).isEqualTo(2);
    }

    @Test
    @DisplayName("재고보다 많이 주문하면 409 OUT_OF_STOCK이고 주문은 저장되지 않는다")
    void outOfStock() throws Exception {
        order(member, KEY, option.getId(), 4)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));

        assertThat(stock()).isEqualTo(3);
        assertThat(orderRepository.findAllByMemberId(member.getId())).isEmpty();
    }

    @Test
    @DisplayName("판매 중지 상품은 409 PRODUCT_NOT_AVAILABLE이다")
    void stoppedProduct() throws Exception {
        ReflectionTestUtils.setField(product, "status", ProductStatus.STOPPED);
        productRepository.save(product);

        order(member, KEY, option.getId(), 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_AVAILABLE"));

        assertThat(stock()).isEqualTo(3);
    }

    @Test
    @DisplayName("없는 옵션이면 404 PRODUCT_OPTION_NOT_FOUND이다")
    void optionNotFound() throws Exception {
        order(member, KEY, 999_999_999L, 1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_OPTION_NOT_FOUND"));
    }

    @Test
    @DisplayName("수량이 0이거나 옵션 id가 없으면 400이다")
    void invalidBody() throws Exception {
        order(member, KEY, option.getId(), 0).andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/orders")
                        .with(auth(member))
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Idempotency-Key 헤더가 없거나 형식이 틀리면 400이다")
    void invalidKey() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .with(auth(member))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(option.getId(), 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_HEADER"));

        order(member, "short-key", option.getId(), 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_IDEMPOTENCY_KEY"));

        order(member, "key with spaces and!!! 0123456789", option.getId(), 1)
                .andExpect(status().isBadRequest());

        assertThat(stock()).isEqualTo(3);
    }

    @Test
    @DisplayName("토큰 없이 주문하면 401이다")
    void withoutToken() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(option.getId(), 1)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("내 주문 목록에는 내 주문만 최신순으로 나온다")
    void myOrders() throws Exception {
        order(member, KEY, option.getId(), 1).andExpect(status().isCreated());
        order(member, KEY_2, option.getId(), 1).andExpect(status().isCreated());
        order(other, KEY, option.getId(), 1).andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders").with(auth(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get("/api/orders").with(auth(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("내 주문 상세는 200, 남의 주문과 없는 주문은 모두 404이다")
    void orderDetail() throws Exception {
        String created = order(member, KEY, option.getId(), 1)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int orderId = ((Number) JsonPath.read(created, "$.id")).intValue();

        mockMvc.perform(get("/api/orders/{id}", orderId).with(auth(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.totalPrice").value(139000));

        mockMvc.perform(get("/api/orders/{id}", orderId).with(auth(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));

        mockMvc.perform(get("/api/orders/{id}", 999_999_999L).with(auth(member)))
                .andExpect(status().isNotFound());
    }

    private ResultActions order(Member who, String key, Long optionId, int quantity) throws Exception {
        return mockMvc.perform(post("/api/orders")
                .with(auth(who))
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(optionId, quantity)));
    }

    private RequestPostProcessor auth(Member who) {
        return jwt().jwt(j -> j.subject(String.valueOf(who.getId())).claim("role", "USER"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private String body(Long optionId, int quantity) {
        return String.format("{\"productOptionId\": %d, \"quantity\": %d}", optionId, quantity);
    }

    private int stock() {
        return productOptionRepository.findById(option.getId()).orElseThrow().getStock();
    }
}
