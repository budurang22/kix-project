package com.kix.domain.review.repository;

import com.kix.domain.review.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByMemberIdAndProductId(Long memberId, Long productId);

    /** 상품의 리뷰 목록, 최신순. */
    @Query(
            value = """
                    select r from Review r
                    join fetch r.member m
                    where r.product.id = :productId
                    order by r.id desc
                    """,
            countQuery = "select count(r) from Review r where r.product.id = :productId")
    Page<Review> findByProduct(@Param("productId") Long productId, Pageable pageable);

    /** 내가 쓴 리뷰 목록, 최신순. 상품이 판매 중지여도 내 리뷰는 보인다. */
    @Query(
            value = """
                    select r from Review r
                    join fetch r.member m
                    join fetch r.product p
                    where r.member.id = :memberId
                    order by r.id desc
                    """,
            countQuery = "select count(r) from Review r where r.member.id = :memberId")
    Page<Review> findByMember(@Param("memberId") Long memberId, Pageable pageable);

    @Query("select r from Review r join fetch r.member m where r.id = :id")
    Optional<Review> findWithMemberById(@Param("id") Long id);

    /** 이 회원이 이 상품의 옵션을 성공적으로 주문한 이력이 있는지. (Order는 예약어와 겹치지 않도록 전체 이름을 쓴다) */
    @Query("""
            select count(o) > 0 from com.kix.domain.order.entity.Order o
            where o.member.id = :memberId
              and o.productOption.product.id = :productId
              and o.status = com.kix.domain.order.entity.OrderStatus.ORDERED
            """)
    boolean hasPurchased(@Param("memberId") Long memberId, @Param("productId") Long productId);

    List<Review> findAllByMemberId(Long memberId);
}
