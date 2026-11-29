package com.kix.domain.product.controller;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.domain.product.repository.ProductRepository;
import java.util.ArrayList;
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
 * 관리자 상품 관리 통합 테스트. 요청마다 별도 트랜잭션으로 커밋되어야 하므로 @Transactional을 쓰지 않고,
 * 이 테스트가 만든 행만 정리한다 (개발용 시드 데이터는 건드리지 않는다).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderService orderService;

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

    private final List<Long> productIds = new ArrayList<>();
    private final List<Member> members = new ArrayList<>();
    private Brand brand;
    private Brand otherBrand;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        brand = brandRepository.save(new Brand("TEST-ADMIN-" + suffix));
        otherBrand = brandRepository.save(new Brand("TEST-ADMIN2-" + suffix));
    }

    @AfterEach
    void tearDown() {
        for (Member member : members) {
            orderRepository.deleteAll(orderRepository.findAllByMemberId(member.getId()));
        }
        for (Long id : productIds) {
            productOptionRepository.deleteAll(productOptionRepository.findByProductIdOrderBySizeMmAsc(id));
            productRepository.deleteById(id);
        }
        brandRepository.deleteById(brand.getId());
        brandRepository.deleteById(otherBrand.getId());
        for (Member member : members) {
            memberRepository.deleteById(member.getId());
        }
    }

    @Test
    @DisplayName("일반 회원은 관리자 API가 403, 토큰이 없으면 401이다")
    void deniedForUserAndAnonymous() throws Exception {
        String body = "{\"name\": \"x\"}";
        List<org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder> requests = List.of(
                post("/api/products").contentType(MediaType.APPLICATION_JSON).content(body),
                patch("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(body),
                delete("/api/products/1"),
                post("/api/products/1/options").contentType(MediaType.APPLICATION_JSON).content(body),
                patch("/api/products/1/options/1").contentType(MediaType.APPLICATION_JSON).content(body),
                get("/api/admin/products"),
                get("/api/admin/products/1"));

        for (var request : requests) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
        for (var request : requests) {
            mockMvc.perform(request.with(user())).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("관리자가 옵션을 포함해 상품을 등록하면 201이고, 공개 상세에서도 조회된다")
    void createProductWithOptions() throws Exception {
        String response = create("""
                {"brandId": %d, "name": "  관리자 등록 상품  ", "price": 159000, "description": "설명", "imageUrl": "/images/a.webp",
                 "options": [{"sizeMm": 280, "stock": 3}, {"sizeMm": 260, "stock": 7}]}
                """.formatted(brand.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("관리자 등록 상품"))
                .andExpect(jsonPath("$.status").value("ON_SALE"))
                .andExpect(jsonPath("$.brandName").value(brand.getName()))
                .andExpect(jsonPath("$.options.length()").value(2))
                .andExpect(jsonPath("$.options[0].sizeMm").value(260))
                .andExpect(jsonPath("$.options[1].sizeMm").value(280))
                .andExpect(jsonPath("$.totalStock").value(10))
                .andExpect(jsonPath("$.soldOut").value(false))
                .andReturn().getResponse().getContentAsString();
        long id = track(response);

        mockMvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("관리자 등록 상품"))
                .andExpect(jsonPath("$.options.length()").value(2));
    }

    @Test
    @DisplayName("옵션 없이도, 판매 중지 상태로도 등록할 수 있다")
    void createWithoutOptionsAndStopped() throws Exception {
        String response = create("""
                {"brandId": %d, "name": "옵션 없는 상품", "price": 1000, "status": "STOPPED"}
                """.formatted(brand.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("STOPPED"))
                .andExpect(jsonPath("$.options.length()").value(0))
                .andExpect(jsonPath("$.soldOut").value(true))
                .andReturn().getResponse().getContentAsString();
        track(response);
    }

    @Test
    @DisplayName("상품 등록 입력 검증: 가격·이름·사이즈·재고·중복 옵션은 400, 없는 브랜드는 404 BRAND_NOT_FOUND")
    void createValidation() throws Exception {
        long before = productRepository.count();

        create("{\"brandId\": %d, \"name\": \"가격 0\", \"price\": 0}".formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"brandId\": %d, \"name\": \"  \", \"price\": 1000}".formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"name\": \"브랜드 없음\", \"price\": 1000}").andExpect(status().isBadRequest());
        create("{\"brandId\": %d, \"name\": \"사이즈 작음\", \"price\": 1000, \"options\": [{\"sizeMm\": 100, \"stock\": 1}]}"
                .formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"brandId\": %d, \"name\": \"사이즈 큼\", \"price\": 1000, \"options\": [{\"sizeMm\": 400, \"stock\": 1}]}"
                .formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"brandId\": %d, \"name\": \"음수 재고\", \"price\": 1000, \"options\": [{\"sizeMm\": 270, \"stock\": -1}]}"
                .formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"brandId\": %d, \"name\": \"중복 옵션\", \"price\": 1000, \"options\": [{\"sizeMm\": 270, \"stock\": 1}, {\"sizeMm\": 270, \"stock\": 2}]}"
                .formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"brandId\": %d, \"name\": \"잘못된 상태\", \"price\": 1000, \"status\": \"UNKNOWN\"}"
                .formatted(brand.getId())).andExpect(status().isBadRequest());
        create("{\"brandId\": 999999999, \"name\": \"없는 브랜드\", \"price\": 1000}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BRAND_NOT_FOUND"));

        assertThat(productRepository.count()).as("검증에 실패한 요청은 상품을 만들지 않는다").isEqualTo(before);
    }

    /** 보이는 글자가 없는 입력: EM SPACE, 전각 공백, NBSP, 제로폭 공백, 그것들의 조합. */
    private static final List<String> INVISIBLE_ONLY =
            List.of(" ", "　", " ", "​", "  　 ​ ");

    @Test
    @DisplayName("보이지 않는 공백만 있는 상품명은 등록도 수정도 400이고 아무것도 바뀌지 않는다 (리뷰 PR #26과 같은 유형의 결함)")
    void invisibleWhitespaceNameIsRejected() throws Exception {
        long before = productRepository.count();
        for (String invisible : INVISIBLE_ONLY) {
            create("{\"brandId\": %d, \"name\": \"%s\", \"price\": 1000}".formatted(brand.getId(), invisible))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
        assertThat(productRepository.count()).as("빈 이름 상품이 저장되면 안 된다").isEqualTo(before);

        long id = createSimple("이름 유지 대상", 100000);
        for (String invisible : INVISIBLE_ONLY) {
            patchProduct(id, "{\"name\": \"%s\"}".formatted(invisible))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
        mockMvc.perform(get("/api/admin/products/{id}", id).with(admin()))
                .andExpect(jsonPath("$.name").value("이름 유지 대상"));
    }

    @Test
    @DisplayName("글자 사이의 유니코드 공백과 이모지가 있는 상품명은 허용한다")
    void unicodeNameIsAllowed() throws Exception {
        String response = create("{\"brandId\": %d, \"name\": \"덩크　로우 😀\", \"price\": 1000}".formatted(brand.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("덩크　로우 😀"))
                .andReturn().getResponse().getContentAsString();
        track(response);
    }

    @Test
    @DisplayName("상품 수정: 보낸 항목만 바뀌고, 빈 문자열은 값을 지우며, 판매 상태도 바꿀 수 있다")
    void updateProduct() throws Exception {
        long id = createSimple("수정 대상", 100000);

        patchProduct(id, "{\"name\": \"새 이름\", \"price\": 120000}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.price").value(120000))
                .andExpect(jsonPath("$.description").value("원래 설명"));
        patchProduct(id, "{\"description\": \"\", \"status\": \"STOPPED\"}")
                .andExpect(jsonPath("$.description").doesNotExist())
                .andExpect(jsonPath("$.status").value("STOPPED"))
                .andExpect(jsonPath("$.name").value("새 이름"));
        patchProduct(id, "{\"status\": \"ON_SALE\", \"brandId\": %d}".formatted(otherBrand.getId()))
                .andExpect(jsonPath("$.status").value("ON_SALE"))
                .andExpect(jsonPath("$.brandName").value(otherBrand.getName()));

        patchProduct(id, "{}").andExpect(status().isBadRequest());
        patchProduct(id, "{\"price\": 0}").andExpect(status().isBadRequest());
        patchProduct(id, "{\"name\": \"   \"}").andExpect(status().isBadRequest());
        patchProduct(id, "{\"brandId\": 999999999}").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BRAND_NOT_FOUND"));
        patchProduct(999_999_999L, "{\"price\": 1000}").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("상품 삭제는 논리 삭제다: 공개·관리자 조회에서 사라지지만 행과 주문 이력은 남는다")
    void deleteIsLogical() throws Exception {
        long id = createWithOption("삭제 대상", 270, 5);
        long optionId = productOptionRepository.findByProductIdOrderBySizeMmAsc(id).get(0).getId();
        Member buyer = memberRepository.save(new Member("admin-del-" + suffix + "@kix.com", "hashed", "구매자"));
        members.add(buyer);
        orderService.createOrder(buyer.getId(), optionId, 1, "admin-del-order-" + suffix + "-0123456789");

        mockMvc.perform(delete("/api/products/{id}", id).with(admin())).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", id)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/products/{id}", id).with(admin())).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/products/{id}", id).with(admin())).andExpect(status().isNotFound());
        patchProduct(id, "{\"price\": 1000}").andExpect(status().isNotFound());

        Product stored = productRepository.findById(id).orElseThrow();
        assertThat(stored.isDeleted()).as("행은 남고 삭제 플래그만 켜진다").isTrue();
        assertThat(productOptionRepository.findByProductIdOrderBySizeMmAsc(id)).as("옵션도 남는다").hasSize(1);
        assertThat(orderRepository.findAllByMemberId(buyer.getId())).as("주문 이력은 보존된다").hasSize(1);
    }

    @Test
    @DisplayName("옵션 추가: 201, 같은 사이즈는 409 OPTION_ALREADY_EXISTS, 범위·재고 오류는 400, 없거나 삭제된 상품은 404")
    void addOption() throws Exception {
        long id = createSimple("옵션 추가 대상", 100000);

        addOption(id, "{\"sizeMm\": 270, \"stock\": 4}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sizeMm").value(270))
                .andExpect(jsonPath("$.stock").value(4))
                .andExpect(jsonPath("$.id").isNotEmpty());
        addOption(id, "{\"sizeMm\": 270, \"stock\": 9}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OPTION_ALREADY_EXISTS"));
        addOption(id, "{\"sizeMm\": 100, \"stock\": 1}").andExpect(status().isBadRequest());
        addOption(id, "{\"sizeMm\": 275, \"stock\": -1}").andExpect(status().isBadRequest());
        addOption(id, "{\"stock\": 1}").andExpect(status().isBadRequest());
        addOption(999_999_999L, "{\"sizeMm\": 270, \"stock\": 1}").andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/products/{id}", id).with(admin())).andExpect(status().isNoContent());
        addOption(id, "{\"sizeMm\": 285, \"stock\": 1}").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("옵션 수정: 재고를 정하거나(stock) 증감(stockDelta)하고, 음수가 되거나 둘을 같이 보내면 거부한다")
    void updateOption() throws Exception {
        long id = createWithOption("옵션 수정 대상", 270, 10);
        long optionId = productOptionRepository.findByProductIdOrderBySizeMmAsc(id).get(0).getId();
        addOption(id, "{\"sizeMm\": 280, \"stock\": 1}").andExpect(status().isCreated());

        patchOption(id, optionId, "{\"stock\": 20}").andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(20));
        patchOption(id, optionId, "{\"stockDelta\": 5}").andExpect(jsonPath("$.stock").value(25));
        patchOption(id, optionId, "{\"stockDelta\": -25}").andExpect(jsonPath("$.stock").value(0));
        patchOption(id, optionId, "{\"stockDelta\": -1}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STOCK_CANNOT_BE_NEGATIVE"));
        patchOption(id, optionId, "{\"stock\": -1}").andExpect(status().isBadRequest());
        patchOption(id, optionId, "{\"stock\": 5, \"stockDelta\": 5}").andExpect(status().isBadRequest());
        patchOption(id, optionId, "{}").andExpect(status().isBadRequest());
        assertThat(productOptionRepository.findById(optionId).orElseThrow().getStock()).as("거부된 요청은 재고를 바꾸지 않는다").isZero();

        patchOption(id, optionId, "{\"sizeMm\": 280}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OPTION_ALREADY_EXISTS"));
        patchOption(id, optionId, "{\"sizeMm\": 290}").andExpect(status().isOk()).andExpect(jsonPath("$.sizeMm").value(290));
        patchOption(id, optionId, "{\"sizeMm\": 100}").andExpect(status().isBadRequest());

        long otherProductId = createSimple("다른 상품", 100000);
        patchOption(otherProductId, optionId, "{\"stock\": 1}").andExpect(status().isNotFound());
        patchOption(id, 999_999_999L, "{\"stock\": 1}").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("관리자 목록은 판매 중지 상품을 포함하고 삭제된 상품은 제외하며, 상태·키워드로 거를 수 있다")
    void adminList() throws Exception {
        long onSale = createWithOption("목록 판매중 " + suffix, 270, 5);
        String stoppedResponse = create("""
                {"brandId": %d, "name": "목록 중지 %s", "price": 1000, "status": "STOPPED", "options": [{"sizeMm": 260, "stock": 0}]}
                """.formatted(brand.getId(), suffix)).andReturn().getResponse().getContentAsString();
        long stopped = track(stoppedResponse);
        long deleted = createSimple("목록 삭제 " + suffix, 1000);
        mockMvc.perform(delete("/api/products/{id}", deleted).with(admin())).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/products").param("brandId", String.valueOf(brand.getId())).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(stopped))
                .andExpect(jsonPath("$.content[0].status").value("STOPPED"))
                .andExpect(jsonPath("$.content[0].optionCount").value(1))
                .andExpect(jsonPath("$.content[0].totalStock").value(0))
                .andExpect(jsonPath("$.content[0].soldOut").value(true))
                .andExpect(jsonPath("$.content[1].id").value(onSale))
                .andExpect(jsonPath("$.content[1].totalStock").value(5));
        mockMvc.perform(get("/api/admin/products").param("brandId", String.valueOf(brand.getId()))
                        .param("status", "STOPPED").with(admin()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(stopped));
        mockMvc.perform(get("/api/admin/products").param("brandId", String.valueOf(brand.getId()))
                        .param("keyword", "판매중").with(admin()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(onSale));
        mockMvc.perform(get("/api/admin/products").param("brandId", String.valueOf(brand.getId()))
                        .param("size", "1").param("page", "1").with(admin()))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get("/api/admin/products").param("status", "BROKEN").with(admin()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/admin/products/{id}", stopped).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOPPED"))
                .andExpect(jsonPath("$.options.length()").value(1));
    }

    @Test
    @DisplayName("브랜드 목록은 토큰 없이 조회할 수 있다")
    void brandsArePublic() throws Exception {
        mockMvc.perform(get("/api/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '%s')]".formatted(brand.getName())).isNotEmpty());
    }

    // ---- 헬퍼

    private ResultActions create(String json) throws Exception {
        return mockMvc.perform(post("/api/products").with(admin()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions patchProduct(long id, String json) throws Exception {
        return mockMvc.perform(patch("/api/products/{id}", id).with(admin()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions addOption(long productId, String json) throws Exception {
        return mockMvc.perform(post("/api/products/{id}/options", productId)
                .with(admin()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions patchOption(long productId, long optionId, String json) throws Exception {
        return mockMvc.perform(patch("/api/products/{id}/options/{optionId}", productId, optionId)
                .with(admin()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createSimple(String name, int price) throws Exception {
        String response = create("""
                {"brandId": %d, "name": "%s", "price": %d, "description": "원래 설명"}
                """.formatted(brand.getId(), name, price)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return track(response);
    }

    private long createWithOption(String name, int sizeMm, int stock) throws Exception {
        String response = create("""
                {"brandId": %d, "name": "%s", "price": 100000, "options": [{"sizeMm": %d, "stock": %d}]}
                """.formatted(brand.getId(), name, sizeMm, stock)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return track(response);
    }

    private long track(String responseBody) {
        long id = ((Number) JsonPath.read(responseBody, "$.id")).longValue();
        productIds.add(id);
        return id;
    }

    private RequestPostProcessor admin() {
        return jwt().jwt(j -> j.subject("1").claim("role", "ADMIN")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private RequestPostProcessor user() {
        return jwt().jwt(j -> j.subject("1").claim("role", "USER")).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
