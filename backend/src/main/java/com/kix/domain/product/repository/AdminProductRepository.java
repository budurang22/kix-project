package com.kix.domain.product.repository;

import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 관리자 전용 조회. 공개 조회(ProductRepository)와 달리 판매 중지 상품도 대상이고 논리 삭제된 상품만 제외한다.
 * 별도 저장소로 둔 이유: 공개 조회 정책(ON_SALE만)이 바뀌어도 관리자 조회가 영향받지 않게 하고, 다른 기능과 충돌하지 않게 하려는 것이다.
 */
public interface AdminProductRepository extends JpaRepository<Product, Long> {

    @Query(
            value = """
                    select p from Product p
                    join fetch p.brand b
                    where p.deleted = false
                      and (:brandId is null or b.id = :brandId)
                      and (:status is null or p.status = :status)
                      and (:keyword is null or p.name like concat('%', :keyword, '%'))
                    """,
            countQuery = """
                    select count(p) from Product p
                    where p.deleted = false
                      and (:brandId is null or p.brand.id = :brandId)
                      and (:status is null or p.status = :status)
                      and (:keyword is null or p.name like concat('%', :keyword, '%'))
                    """)
    Page<Product> search(
            @Param("brandId") Long brandId,
            @Param("status") ProductStatus status,
            @Param("keyword") String keyword,
            Pageable pageable);

    Optional<Product> findByIdAndDeletedFalse(Long id);
}
