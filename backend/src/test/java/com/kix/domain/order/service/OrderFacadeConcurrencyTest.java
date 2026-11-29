package com.kix.domain.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.order.dto.OrderCreateRequest;
import com.kix.domain.order.exception.IdempotencyKeyConflictException;
import com.kix.domain.order.repository.OrderRepository;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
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
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Facade를 통한 동시 요청을 실제 MySQL에서 검증한다. 요청마다 별도 트랜잭션이어야 하므로 @Transactional을 쓰지 않고,
 * 이 테스트가 만든 행만 id로 정리한다.
 */
@SpringBootTest
class OrderFacadeConcurrencyTest {

    private static final int THREADS = 10;
    private static final String KEY = "facade-cc-key-0123456789";

    @Autowired
    private OrderFacade orderFacade;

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
    private ProductOption optionA;
    private ProductOption optionB;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        member = memberRepository.save(new Member("order-facade-cc-" + suffix + "@kix.com", "hashed", "주문자"));
        brand = brandRepository.save(new Brand("TEST-FACADE-CC-" + suffix));
        product = productRepository.save(new Product(brand, "덩크 로우", 139000, null, null));
        optionA = productOptionRepository.save(new ProductOption(product, 270, 1));
        optionB = productOptionRepository.save(new ProductOption(product, 275, 1));
    }

    @AfterEach
    void tearDown() {
        orderRepository.deleteAll(orderRepository.findAllByMemberId(member.getId()));
        productOptionRepository.deleteById(optionA.getId());
        productOptionRepository.deleteById(optionB.getId());
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
        memberRepository.deleteById(member.getId());
    }

    @Test
    @DisplayName("재고 1개에 같은 키·같은 내용 10건이 동시에 오면 201은 1건, 나머지 9건은 200이고 재고 부족은 0건이다")
    void sameKeySameRequest() throws Exception {
        List<Callable<OrderResult>> tasks = IntStream.range(0, THREADS)
                .mapToObj(i -> (Callable<OrderResult>) () -> orderFacade.placeOrder(
                        member.getId(), new OrderCreateRequest(optionA.getId(), 1), KEY))
                .toList();

        List<Object> outcomes = runConcurrently(tasks);

        assertThat(outcomes.stream().filter(Throwable.class::isInstance).toList()).as("예외").isEmpty();
        List<OrderResult> results = outcomes.stream().map(OrderResult.class::cast).toList();
        assertThat(results.stream().filter(OrderResult::created).count()).isEqualTo(1);
        assertThat(results.stream().filter(r -> !r.created()).count()).isEqualTo(THREADS - 1);
        assertThat(results.stream().map(r -> r.order().orderNumber()).distinct().toList()).hasSize(1);
        assertThat(orderRepository.findAllByMemberId(member.getId())).hasSize(1);
        assertThat(stockOf(optionA)).isZero();
    }

    @Test
    @DisplayName("같은 키를 서로 다른 옵션으로 동시에 보내면 주문은 1건만 생기고, 진 쪽은 409이며 그 옵션 재고는 그대로다")
    void sameKeyDifferentOptions() throws Exception {
        List<Callable<OrderResult>> tasks = IntStream.range(0, THREADS)
                .mapToObj(i -> {
                    Long optionId = i % 2 == 0 ? optionA.getId() : optionB.getId();
                    return (Callable<OrderResult>) () -> orderFacade.placeOrder(
                            member.getId(), new OrderCreateRequest(optionId, 1), KEY);
                })
                .toList();

        List<Object> outcomes = runConcurrently(tasks);

        List<Object> unexpected = outcomes.stream()
                .filter(o -> !(o instanceof OrderResult) && !(o instanceof IdempotencyKeyConflictException))
                .toList();
        assertThat(unexpected).as("예상하지 못한 예외").isEmpty();

        List<OrderResult> results = outcomes.stream()
                .filter(OrderResult.class::isInstance).map(OrderResult.class::cast).toList();
        List<Object> conflicts = outcomes.stream().filter(IdempotencyKeyConflictException.class::isInstance).toList();

        OrderResult created = results.stream().filter(OrderResult::created).findFirst().orElseThrow();
        assertThat(results.stream().filter(OrderResult::created).count()).isEqualTo(1);
        Long winner = created.order().productOptionId();
        ProductOption winnerOption = winner.equals(optionA.getId()) ? optionA : optionB;
        ProductOption loserOption = winner.equals(optionA.getId()) ? optionB : optionA;

        assertThat(results).hasSize(THREADS / 2);
        assertThat(results.stream().map(r -> r.order().productOptionId()).distinct().toList()).containsExactly(winner);
        assertThat(conflicts).hasSize(THREADS / 2);
        assertThat(orderRepository.findAllByMemberId(member.getId())).hasSize(1);
        assertThat(stockOf(winnerOption)).isZero();
        assertThat(stockOf(loserOption)).as("진 쪽 옵션의 재고 차감은 롤백되어야 한다").isEqualTo(1);
    }

    private int stockOf(ProductOption option) {
        return productOptionRepository.findById(option.getId()).orElseThrow().getStock();
    }

    /** 모든 작업을 같은 순간에 출발시키고, 결과(OrderResult 또는 던져진 예외)를 모아 돌려준다. */
    private List<Object> runConcurrently(List<Callable<OrderResult>> tasks) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (Callable<OrderResult> task : tasks) {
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
