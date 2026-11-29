
package com.kix.domain.product.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.kix.domain.product.entity.Brand;
import com.kix.domain.product.entity.Product;
import com.kix.domain.product.entity.ProductOption;
import com.kix.domain.product.entity.ProductStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ProductRepositoryTest {

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductOptionRepository productOptionRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    @DisplayName("브랜드, 상품, 옵션을 저장하고 옵션으로 상품을 조회한다")
    void saveBrandProductOption() {
        // given
        // NOTE: 실제 브랜드명(New Balance)은 개발 시드와 uk_brands_name(대소문자 무시)이 충돌하므로 TEST- 접두어를 쓴다
        Brand brand = brandRepository.save(new Brand("TEST-NEW-BALANCE"));
        Product product = productRepository.save(
                new Product(brand, "993", 259000, "클래식 러닝화", null));

        // when
        ProductOption option = productOptionRepository.save(new ProductOption(product, 270, 10));

        // then
        assertThat(option.getId()).isNotNull();
        assertThat(option.getProduct().getName()).isEqualTo("993");
    }

    @Test
    @DisplayName("search는 삭제된 상품과 다른 브랜드의 상품을 제외한다")
    void searchExcludesDeletedAndOtherBrand() {
        // given
        Brand brand = brandRepository.save(new Brand("TEST-SEARCH"));
        Brand other = brandRepository.save(new Brand("TEST-OTHER"));
        productRepository.save(new Product(brand, "검색 대상", 100000, null, null));
        Product deleted = productRepository.save(
                new Product(brand, "삭제 대상", 100000, null, null));
        productRepository.save(new Product(other, "다른 브랜드", 100000, null, null));
        entityManager.flush();
        entityManager.createNativeQuery("update products set is_deleted = 1 where id = :id")
                .setParameter("id", deleted.getId())
                .executeUpdate();
        entityManager.clear();

        // when
        Page<Product> result = productRepository.search(brand.getId(), null, PageRequest.of(0, 20));

        // then
        assertThat(result.getContent()).extracting(Product::getName).containsExactly("검색 대상");
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("search는 상품명에 키워드가 포함된 상품만 조회한다")
    void searchByKeyword() {
        // given
        Brand brand = brandRepository.save(new Brand("TEST-KEYWORD"));
        productRepository.save(new Product(brand, "덩크 로우 테스트", 100000, null, null));
        productRepository.save(new Product(brand, "에어포스 테스트", 100000, null, null));

        // when
        Page<Product> result = productRepository.search(brand.getId(), "덩크", PageRequest.of(0, 20));

        // then
        assertThat(result.getContent()).extracting(Product::getName).containsExactly("덩크 로우 테스트");
    }

    @Test
    @DisplayName("search는 판매 중지 상품을 제외하고, 전체 품절이어도 판매 중이면 포함한다")
    void searchExcludesStoppedButKeepsSoldOut() {
        // given
        Brand brand = brandRepository.save(new Brand("TEST-STOPPED"));
        productRepository.save(new Product(brand, "판매 중", 100000, null, null));
        Product soldOut = productRepository.save(new Product(brand, "전체 품절", 100000, null, null));
        productOptionRepository.save(new ProductOption(soldOut, 270, 0));
        Product stopped = productRepository.save(new Product(brand, "판매 중지", 100000, null, null));
        ReflectionTestUtils.setField(stopped, "status", ProductStatus.STOPPED);
        productRepository.save(stopped);
        entityManager.flush();
        entityManager.clear();

        // when
        Page<Product> result = productRepository.search(brand.getId(), null, PageRequest.of(0, 20));

        // then
        assertThat(result.getContent()).extracting(Product::getName)
                .containsExactlyInAnyOrder("판매 중", "전체 품절");
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(productRepository.findByIdAndStatusAndDeletedFalse(stopped.getId(), ProductStatus.ON_SALE)).isEmpty();
        assertThat(productRepository.findByIdAndStatusAndDeletedFalse(soldOut.getId(), ProductStatus.ON_SALE)).isPresent();
        // 관리자용 조회는 판매 중지 상품도 찾는다
        assertThat(productRepository.findByIdAndDeletedFalse(stopped.getId())).isPresent();
    }
}