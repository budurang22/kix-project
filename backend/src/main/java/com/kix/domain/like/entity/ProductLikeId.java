package com.kix.domain.like.entity;

import java.io.Serializable;
import java.util.Objects;

/** product_likes의 복합 기본키 (member_id, product_id). */
public class ProductLikeId implements Serializable {

    private Long memberId;
    private Long productId;

    protected ProductLikeId() {
    }

    public ProductLikeId(Long memberId, Long productId) {
        this.memberId = memberId;
        this.productId = productId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProductLikeId other)) {
            return false;
        }
        return Objects.equals(memberId, other.memberId) && Objects.equals(productId, other.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, productId);
    }
}
