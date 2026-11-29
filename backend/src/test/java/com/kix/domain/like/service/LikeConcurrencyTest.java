package com.kix.domain.like.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kix.domain.like.repository.ProductLikeRepository;
import com.kix.domain.member.entity.Member;
import com.kix.domain.member.repository.MemberRepository;
import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.repository.BrandRepository;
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

/** 실제 MySQL에서 좋아요 동시 요청을 검증한다. @Transactional 없이 스레드마다 각자 커밋한다. */
@SpringBootTest
class LikeConcurrencyTest {

    private static final int THREADS = 20;

    @Autowired
    private LikeService likeService;

    @Autowired
    private ProductLikeRepository productLikeRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    private final List<Member> members = new ArrayList<>();
    private Brand brand;
    private Product product;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < THREADS; i++) {
            members.add(memberRepository.save(new Member("like-cc-" + i + "-" + suffix + "@kix.com", "hashed", "동시" + i)));
        }
        brand = brandRepository.save(new Brand("TEST-LIKE-CC-" + suffix));
        product = productRepository.save(new Product(brand, "동시 좋아요 대상", 100000, null, null));
    }

    @AfterEach
    void tearDown() {
        for (Member member : members) {
            likeService.unlike(member.getId(), product.getId());
            memberRepository.deleteById(member.getId());
        }
        productRepository.deleteById(product.getId());
        brandRepository.deleteById(brand.getId());
    }

    @Test
    @DisplayName("같은 회원이 같은 상품에 20번 동시에 좋아요를 눌러도 예외 없이 한 건만 남는다")
    void sameMemberConcurrentLikes() throws Exception {
        Long memberId = members.get(0).getId();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            tasks.add(() -> {
                likeService.like(memberId, product.getId());
                return null;
            });
        }

        List<Object> outcomes = runConcurrently(tasks);

        assertThat(outcomes.stream().filter(Throwable.class::isInstance).toList()).as("예외").isEmpty();
        assertThat(productLikeRepository.countByProductId(product.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("서로 다른 회원 20명이 동시에 좋아요를 누르면 정확히 20건이 남는다")
    void differentMembersConcurrentLikes() throws Exception {
        List<Callable<Void>> tasks = new ArrayList<>();
        for (Member member : members) {
            tasks.add(() -> {
                likeService.like(member.getId(), product.getId());
                return null;
            });
        }

        List<Object> outcomes = runConcurrently(tasks);

        assertThat(outcomes.stream().filter(Throwable.class::isInstance).toList()).as("예외").isEmpty();
        assertThat(productLikeRepository.countByProductId(product.getId())).isEqualTo(THREADS);
        assertThat(likeService.getLikeInfo(product.getId(), members.get(5).getId()).liked()).isTrue();
    }

    private List<Object> runConcurrently(List<Callable<Void>> tasks) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (Callable<Void> task : tasks) {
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
