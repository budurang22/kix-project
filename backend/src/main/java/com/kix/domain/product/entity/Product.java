package com.kix.domain.product.entity;

import com.kix.domain.product.exception.InvalidProductRequestException;
import com.kix.global.validation.VisibleText;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private int price;

    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ProductStatus status;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted;

    public Product(Brand brand, String name, int price, String description, String imageUrl) {
        this.brand = brand;
        this.name = name;
        this.price = price;
        this.description = description;
        this.imageUrl = imageUrl;
        this.status = ProductStatus.ON_SALE;
        this.deleted = false;
    }

    public boolean isOrderable() {
        return status == ProductStatus.ON_SALE && !deleted;
    }

    /**
     * 관리자 수정. 바꿀 값만 넘긴다(null이면 그대로 둔다).
     * description·imageUrl은 빈 문자열을 보내면 값을 지운다(null로 저장).
     */
    public void update(String name, Integer price, String description, String imageUrl) {
        if (name != null) {
            requireValidName(name);
            this.name = name.strip();
        }
        if (price != null) {
            requireValidPrice(price);
            this.price = price;
        }
        if (description != null) {
            this.description = description.isBlank() ? null : description.strip();
        }
        if (imageUrl != null) {
            this.imageUrl = imageUrl.isBlank() ? null : imageUrl.strip();
        }
    }

    /** 요청 검증(@Pattern)과 같은 기준(VisibleText)을 쓴다. 유니코드 공백만 있는 이름도 거부한다. */
    public static void requireValidName(String name) {
        if (!VisibleText.isPresent(name) || name.strip().length() > 200) {
            throw new InvalidProductRequestException("상품명은 보이는 글자가 있어야 하고 200자 이하여야 합니다.");
        }
    }

    public static void requireValidPrice(int price) {
        if (price < 1) {
            throw new InvalidProductRequestException("가격은 1원 이상이어야 합니다.");
        }
    }

    public void changeBrand(Brand brand) {
        this.brand = brand;
    }

    public void changeStatus(ProductStatus status) {
        this.status = status;
    }

    /** 논리 삭제. 주문 이력이 이 상품을 참조하므로 행은 지우지 않는다. */
    public void markDeleted() {
        this.deleted = true;
    }
}
