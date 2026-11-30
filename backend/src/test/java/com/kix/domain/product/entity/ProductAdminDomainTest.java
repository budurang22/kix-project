package com.kix.domain.product.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kix.domain.product.exception.InvalidProductRequestException;
import com.kix.domain.product.exception.InvalidStockException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** DB 없이 실행되는 관리자 변경 규칙 테스트. */
class ProductAdminDomainTest {

    private Product newProduct() {
        return new Product(new Brand("TEST"), "덩크 로우", 139000, "설명", "/images/a.webp");
    }

    @Test
    @DisplayName("update는 보낸 값만 바꾸고 null은 그대로 둔다")
    void updateChangesOnlyGivenValues() {
        Product product = newProduct();

        product.update("  새 이름  ", null, null, null);

        assertThat(product.getName()).isEqualTo("새 이름");
        assertThat(product.getPrice()).isEqualTo(139000);
        assertThat(product.getDescription()).isEqualTo("설명");
        assertThat(product.getImageUrl()).isEqualTo("/images/a.webp");
    }

    @Test
    @DisplayName("description·imageUrl은 빈 문자열을 보내면 값이 지워진다")
    void blankClearsOptionalFields() {
        Product product = newProduct();

        product.update(null, null, "  ", "");

        assertThat(product.getDescription()).isNull();
        assertThat(product.getImageUrl()).isNull();
    }

    @Test
    @DisplayName("상품명이 비었거나 가격이 1 미만이면 거부한다")
    void updateRejectsInvalidValues() {
        Product product = newProduct();

        assertThatThrownBy(() -> product.update("  ", null, null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> product.update("가".repeat(201), null, null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> product.update(null, 0, null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(product.getName()).isEqualTo("덩크 로우");
        assertThat(product.getPrice()).isEqualTo(139000);
    }

    @Test
    @DisplayName("판매 상태 변경과 논리 삭제는 주문 가능 여부에 반영된다")
    void statusAndDeletion() {
        Product product = newProduct();
        assertThat(product.isOrderable()).isTrue();

        product.changeStatus(ProductStatus.STOPPED);
        assertThat(product.isOrderable()).isFalse();

        product.changeStatus(ProductStatus.ON_SALE);
        assertThat(product.isOrderable()).isTrue();

        product.markDeleted();
        assertThat(product.isDeleted()).isTrue();
        assertThat(product.isOrderable()).isFalse();
    }

    @Test
    @DisplayName("재고는 정한 값으로 바꾸거나 증감시킬 수 있고, 결과가 음수가 되면 거부한다")
    void stockChanges() {
        ProductOption option = new ProductOption(newProduct(), 270, 10);

        option.changeStock(3);
        assertThat(option.getStock()).isEqualTo(3);

        option.adjustStock(7);
        assertThat(option.getStock()).isEqualTo(10);

        option.adjustStock(-10);
        assertThat(option.getStock()).isZero();

        assertThatThrownBy(() -> option.adjustStock(-1)).isInstanceOf(InvalidStockException.class);
        assertThatThrownBy(() -> option.changeStock(-1)).isInstanceOf(InvalidStockException.class);
        assertThat(option.getStock()).isZero();
    }

    @Test
    @DisplayName("재고 증감이 int 범위를 넘으면 거부한다")
    void stockOverflowIsRejected() {
        ProductOption option = new ProductOption(newProduct(), 270, Integer.MAX_VALUE);

        assertThatThrownBy(() -> option.adjustStock(1)).isInstanceOf(InvalidStockException.class);
        assertThat(option.getStock()).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    @DisplayName("보이지 않는 공백만 있는 상품명은 InvalidProductRequestException이고 기존 이름은 그대로다")
    void invisibleNameIsRejected() {
        Product product = newProduct();

        for (String invisible : new String[] {" ", "　", " ", "​", "", "   "}) {
            assertThatThrownBy(() -> product.update(invisible, null, null, null))
                    .isInstanceOf(InvalidProductRequestException.class)
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Product.requireValidName(invisible))
                    .isInstanceOf(InvalidProductRequestException.class);
        }
        assertThatThrownBy(() -> Product.requireValidName(null)).isInstanceOf(InvalidProductRequestException.class);
        assertThatThrownBy(() -> Product.requireValidPrice(0)).isInstanceOf(InvalidProductRequestException.class);
        assertThat(product.getName()).isEqualTo("덩크 로우");

        product.update("덩크　로우 😀", null, null, null);
        assertThat(product.getName()).isEqualTo("덩크　로우 😀");
    }

    @Test
    @DisplayName("사이즈는 150~350mm만 허용한다")
    void sizeRange() {
        ProductOption option = new ProductOption(newProduct(), 270, 1);

        option.changeSize(150);
        option.changeSize(350);
        assertThat(option.getSizeMm()).isEqualTo(350);

        assertThatThrownBy(() -> option.changeSize(149)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> option.changeSize(351)).isInstanceOf(IllegalArgumentException.class);
        assertThat(option.getSizeMm()).isEqualTo(350);
    }
}
