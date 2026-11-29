package com.kix.domain.product.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.order.repository.OrderRepository;
import com.kix.domain.order.service.OrderService;
import com.kix.domain.product.dto.AdminOptionUpdateRequest;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.exception.InsufficientStockException;
import com.kix.domain.product.repository.BrandRepository;
import com.kix.domain.product.repository.ProductOptionRepository;
import com.kix.domain.product.repository.ProductRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 관리자 재고 변경과 주문(재고 차감)이 실제 MySQL에서 동시에 일어나는 경우를 검증한다(T-07).
 * @Transactional 없이 스레드마다 각자 커밋한다. 이 테스트가 만든 행만 정리한다.
 */
@SpringBootTest
class AdminStockConcurrencyTest {

    @Autowired
    private AdminProductService adminProductService;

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

    private Member member;
    private Brand brand;
    private Product product;
    private ProductOption option;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        member = memberRepository.save(new Member("admin-cc-" + suffix + "@kix.com", "hashed", "동시주문자"));
        brand = brandRepository.save(new Brand("TEST-ADMIN-CC-" + suffix));
        product = productRepository.save(new Product(brand, "관리자 동시성 대상", 100000, null, null));
    }

    @AfterEach
    void tearDown() {
        orderRepository.deleteAll(orderRepository.findAllByMemberId(member.getId()));
        productOptionRepository.deleteAll(productOptionRepository.findByProductIdOrderBySizeMmAsc(product.getId()));
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
        memberRepository.deleteById(member.getId());
    }

    @Test
    @DisplayName("주문 20건과 관리자 입고(+3) 10건이 동시에 와도 최종 재고 = 초기 + 입고 − 판매 수량이다")
    void deltaPreservesSales() throws Exception {
        option = productOptionRepository.save(new ProductOption(product, 270, 50));
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String key = "admin-cc-order-" + i + "-" + suffix + "-0123456789";
            tasks.add(() -> orderService.createOrder(member.getId(), option.getId(), 1, key));
        }
        for (int i = 0; i < 10; i++) {
            tasks.add(() -> adminProductService.updateOption(
                    product.getId(), option.getId(), new AdminOptionUpdateRequest(null, null, 3)));
        }

        List<Object> outcomes = runConcurrently(tasks);

        assertThat(outcomes.stream().filter(Throwable.class::isInstance).toList()).as("예외").isEmpty();
        assertThat(orderRepository.findAllByMemberId(member.getId())).hasSize(20);
        assertThat(stock()).as("최종 재고 = 50 + 30 − 20").isEqualTo(60);
    }

    @Test
    @DisplayName("재고가 부족한 상황에서 주문 10건과 입고(+2)가 경쟁해도 재고가 음수가 되지 않고 판매 수량만큼만 줄어든다")
    void scarceStockWithRestock() throws Exception {
        option = productOptionRepository.save(new ProductOption(product, 270, 3));
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String key = "admin-cc-scarce-" + i + "-" + suffix + "-0123456789";
            tasks.add(() -> orderService.createOrder(member.getId(), option.getId(), 1, key));
        }
        tasks.add(() -> adminProductService.updateOption(
                product.getId(), option.getId(), new AdminOptionUpdateRequest(null, null, 2)));

        List<Object> outcomes = runConcurrently(tasks);

        long outOfStock = outcomes.stream().filter(InsufficientStockException.class::isInstance).count();
        List<Object> unexpected = outcomes.stream()
                .filter(Throwable.class::isInstance).filter(o -> !(o instanceof InsufficientStockException)).toList();
        int sold = orderRepository.findAllByMemberId(member.getId()).size();

        assertThat(unexpected).as("예상하지 못한 예외").isEmpty();
        assertThat(sold + outOfStock).as("주문 10건은 성공 또는 재고 부족뿐").isEqualTo(10);
        assertThat(sold).as("입고 시점에 따라 3~5건").isBetween(3, 5);
        assertThat(stock()).as("최종 재고 = 3 + 2 − 판매 수량").isEqualTo(5 - sold);
    }

    private int stock() {
        return productOptionRepository.findById(option.getId()).orElseThrow().getStock();
    }

    private List<Object> runConcurrently(List<Callable<Object>> tasks) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (Callable<Object> task : tasks) {
            futures.add(executor.submit((Callable<Object>) () -> {
                ready.countDown();
                start.await();
                try {
                    return task.call();
                } catch (Throwable t) {
                    return t;
                }
            }));
        }
        ready.await();
        start.countDown();
        List<Object> outcomes = new ArrayList<>();
        for (Future<Object> future : futures) {
            outcomes.add(future.get(60, TimeUnit.SECONDS));
        }
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);
        return outcomes;
    }
}
