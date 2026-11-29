package com.kix.domain.product.entity;

import com.kix.domain.product.exception.InsufficientStockException;
import com.kix.domain.product.exception.InvalidProductRequestException;
import com.kix.domain.product.exception.InvalidStockException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "product_options")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductOption {

    public static final int MIN_SIZE_MM = 150;
    public static final int MAX_SIZE_MM = 350;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "size_mm", nullable = false)
    private int sizeMm;

    @Column(nullable = false)
    private int stock;

    public ProductOption(Product product, int sizeMm, int stock) {
        this.product = product;
        this.sizeMm = sizeMm;
        this.stock = stock;
    }

    ProductOption(int sizeMm, int stock) {
        this.sizeMm = sizeMm;
        this.stock = stock;
    }

    public void decreaseStock(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("수량은 1 이상이어야 합니다.");
        }

        if (stock < quantity) {
            throw new InsufficientStockException("재고가 부족합니다. 재고=" + stock + ", 요청=" + quantity);
        }
        stock -= quantity;
    }

    /** 관리자: 재고를 정한 값으로 바꾼다. */
    public void changeStock(int stock) {
        if (stock < 0) {
            throw new InvalidStockException();
        }
        this.stock = stock;
    }

    /** 관리자: 재고를 늘리거나(+) 줄인다(-). 결과가 음수가 되면 거부한다. 주문과 경쟁해도 판매 수량이 보존된다. */
    public void adjustStock(int delta) {
        long result = (long) stock + delta;
        if (result < 0 || result > Integer.MAX_VALUE) {
            throw new InvalidStockException();
        }
        this.stock = (int) result;
    }

    public void changeSize(int sizeMm) {
        if (sizeMm < MIN_SIZE_MM || sizeMm > MAX_SIZE_MM) {
            throw new InvalidProductRequestException("사이즈는 150~350mm여야 합니다.");
        }
        this.sizeMm = sizeMm;
    }
}
