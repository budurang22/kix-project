package com.kix.domain.review.repository;

import com.kix.domain.review.entity.ReviewComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewCommentRepository extends JpaRepository<ReviewComment, Long> {

    /** 리뷰의 댓글 목록, 오래된 순(대화 순서). */
    @Query(
            value = """
                    select c from ReviewComment c
                    join fetch c.member m
                    where c.review.id = :reviewId
                    order by c.id asc
                    """,
            countQuery = "select count(c) from ReviewComment c where c.review.id = :reviewId")
    Page<ReviewComment> findByReview(@Param("reviewId") Long reviewId, Pageable pageable);

    @Query("select c from ReviewComment c join fetch c.member m where c.id = :id")
    Optional<ReviewComment> findWithMemberById(@Param("id") Long id);

    List<ReviewComment> findAllByMemberId(Long memberId);

    long countByReviewId(Long reviewId);
}
