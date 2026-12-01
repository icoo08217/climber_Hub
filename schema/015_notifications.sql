CREATE TABLE notifications (
    notification_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '알림 식별 번호',
    member_id BIGINT NOT NULL COMMENT '알림 수신 회원 식별 번호',
    reservation_id BIGINT NOT NULL COMMENT '연결된 예약 식별 번호',
    type VARCHAR(40) NOT NULL COMMENT '알림 유형',
    title VARCHAR(255) NOT NULL COMMENT '알림 제목',
    message VARCHAR(1000) NOT NULL COMMENT '알림 내용',
    read_at DATETIME(6) NULL COMMENT '회원이 알림을 읽은 시각',
    created_at DATETIME(6) NULL COMMENT '생성 일시',
    created_by VARCHAR(255) NULL COMMENT '생성자',
    updated_at DATETIME(6) NULL COMMENT '최종 수정 일시',
    updated_by VARCHAR(255) NULL COMMENT '최종 수정자',
    PRIMARY KEY (notification_id),
    KEY idx_notifications_member_read_created (member_id, read_at, created_at),
    KEY idx_notifications_reservation (reservation_id),
    CONSTRAINT fk_notifications_member FOREIGN KEY (member_id) REFERENCES members (member_id),
    CONSTRAINT fk_notifications_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (reservation_id),
    CONSTRAINT chk_notifications_type CHECK (
        type IN ('RESERVATION_APPROVED', 'RESERVATION_REJECTED', 'RESERVATION_CANCELLED')
    )
) COMMENT='회원 인앱 알림';
