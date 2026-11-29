package com.kix.domain.like.service;

/** 상품 상세 응답에 붙는 좋아요 정보. liked는 로그인하지 않았으면 항상 false다. */
public record LikeInfo(long likeCount, boolean liked) {
}
