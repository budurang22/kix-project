package com.kix.domain.like.repository;

import com.kix.domain.like.entity.ProductLike;
import com.kix.domain.like.entity.ProductLikeId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductLikeRepository extends JpaRepository<ProductLike, ProductLikeId> {

    /**
     * 이미 있으면 아무것도 하지 않는다(MySQL INSERT IGNORE). 같은 요청이 동시에 여러 번 와도 예외 없이 한 건만 남는다.
     * 주의: INSERT IGNORE는 중복뿐 아니라 다른 오류도 경고로 바꿀 수 있어, 호출 전에 상품 존재를 먼저 확인한다.
     */
    @Modifying
    @Query(value = "insert ignore into product_likes (member_id, product_id) values (:memberId, :productId)",
            nativeQuery = true)
    int insertIgnore(@Param("memberId") Long memberId, @Param("productId") Long productId);

    @Modifying
    @Query("delete from ProductLike l where l.memberId = :memberId and l.productId = :productId")
    int deleteLike(@Param("memberId") Long memberId, @Param("productId") Long productId);

    long countByProductId(Long productId);

    boolean existsByMemberIdAndProductId(Long memberId, Long productId);

    /** 내 좋아요 목록: 좋아요 최신순, 공개 중(ON_SALE, 삭제되지 않음)인 상품만. */
    @Query(
            value = """
                    select l from ProductLike l
                    join fetch l.product p
                    join fetch p.brand b
                    where l.memberId = :memberId
                      and p.deleted = false
                      and p.status = com.kix.domain.product.entity.ProductStatus.ON_SALE
                    order by l.createdAt desc, l.productId desc
                    """,
            countQuery = """
                    select count(l) from ProductLike l
                    join l.product p
                    where l.memberId = :memberId
                      and p.deleted = false
                      and p.status = com.kix.domain.product.entity.ProductStatus.ON_SALE
                    """)
    Page<ProductLike> findMyLikes(@Param("memberId") Long memberId, Pageable pageable);
}
