package com.kix.domain.product.repository;

import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * 공개 상품 목록. 판매 중(ON_SALE)이고 삭제되지 않은 상품만 조회한다.
     * 전체 품절 상품은 ON_SALE이면 포함된다(soldOut은 서비스에서 계산). 관리자 조회는 별도 쿼리를 쓴다.
     */
    @Query(
            value = """
                    select p from Product p
                    join fetch p.brand b
                    where p.deleted = false
                      and p.status = com.kix.domain.product.entity.ProductStatus.ON_SALE
                      and (:brandId is null or b.id = :brandId)
                      and (:keyword is null or p.name like concat('%', :keyword, '%'))
                    """,
            countQuery = """
                    select count(p) from Product p
                    where p.deleted = false
                      and p.status = com.kix.domain.product.entity.ProductStatus.ON_SALE
                      and (:brandId is null or p.brand.id = :brandId)
                      and (:keyword is null or p.name like concat('%', :keyword, '%'))
                    """)
    Page<Product> search(
            @Param("brandId") Long brandId,
            @Param("keyword") String keyword,
            Pageable pageable);

    /** 관리자용: 판매 중지 상품도 포함하고 삭제된 상품만 제외한다. */
    Optional<Product> findByIdAndDeletedFalse(Long id);

    /** 공개 상세 조회용: 판매 중이 아니거나 삭제된 상품은 없는 것처럼 취급한다. */
    Optional<Product> findByIdAndStatusAndDeletedFalse(Long id, ProductStatus status);
}
