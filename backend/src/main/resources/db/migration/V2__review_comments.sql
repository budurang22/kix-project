-- 리뷰 댓글 (REV-02). 1단계 댓글만 둔다(대댓글 없음).
-- 리뷰를 삭제하면 댓글도 함께 삭제된다(ON DELETE CASCADE). 회원 FK에는 CASCADE를 걸지 않는다.
-- 이미 운영 중인 DB에는 이 파일을 직접 한 번 실행해야 한다(초기화 스크립트는 빈 볼륨에서만 실행됨).
CREATE TABLE review_comments
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    review_id  BIGINT       NOT NULL,
    member_id  BIGINT       NOT NULL,
    content    VARCHAR(500) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_review_comments_review_id FOREIGN KEY (review_id) REFERENCES reviews (id) ON DELETE CASCADE,
    CONSTRAINT fk_review_comments_member_id FOREIGN KEY (member_id) REFERENCES members (id),
    INDEX idx_review_comments_review_id (review_id, id)
);
