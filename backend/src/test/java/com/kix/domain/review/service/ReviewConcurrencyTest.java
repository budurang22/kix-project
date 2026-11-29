package com.kix.domain.review.service;

import static org.assertj.core.api.Assertions.assertThat;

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
import com.kix.domain.review.exception.ReviewAlreadyExistsException;
import com.kix.domain.review.repository.ReviewRepository;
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

/** 실제 MySQL에서 같은 회원의 동시 리뷰 작성을 검증한다. @Transactional 없이 스레드마다 각자 커밋한다. */
@SpringBootTest
class ReviewConcurrencyTest {

    private static final int THREADS = 10;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ReviewRepository reviewRepository;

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

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        member = memberRepository.save(new Member("review-cc-" + suffix + "@kix.com", "hashed", "동시작성자"));
        brand = brandRepository.save(new Brand("TEST-REVIEW-CC-" + suffix));
        product = productRepository.save(new Product(brand, "동시 리뷰 대상", 100000, null, null));
        option = productOptionRepository.save(new ProductOption(product, 270, 5));
        orderService.createOrder(member.getId(), option.getId(), 1, "review-cc-order-" + suffix + "-0123456789");
    }

    @AfterEach
    void tearDown() {
        reviewRepository.deleteAll(reviewRepository.findAllByMemberId(member.getId()));
        orderRepository.deleteAll(orderRepository.findAllByMemberId(member.getId()));
        productOptionRepository.deleteById(option.getId());
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
        memberRepository.deleteById(member.getId());
    }

    @Test
    @DisplayName("같은 회원이 같은 상품에 리뷰를 10건 동시에 쓰면 정확히 1건만 저장되고 나머지는 중복 예외다")
    void concurrentCreate() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            futures.add(executor.submit((Callable<Object>) () -> {
                ready.countDown();
                start.await();
                try {
                    return reviewService.create(member.getId(), product.getId(), new ReviewCreateRequest(5, "동시 리뷰"));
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

        List<Object> duplicates = outcomes.stream().filter(ReviewAlreadyExistsException.class::isInstance).toList();
        List<Object> unexpected = outcomes.stream()
                .filter(Throwable.class::isInstance).filter(o -> !(o instanceof ReviewAlreadyExistsException)).toList();
        assertThat(unexpected).as("예상하지 못한 예외").isEmpty();
        assertThat(outcomes.size() - duplicates.size()).as("성공 건수").isEqualTo(1);
        assertThat(duplicates).hasSize(THREADS - 1);
        assertThat(reviewRepository.findAllByMemberId(member.getId())).hasSize(1);
    }
}
