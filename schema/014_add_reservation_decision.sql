ALTER TABLE reservation
    MODIFY COLUMN status ENUM('READY', 'APPROVED', 'REJECTED', 'CANCEL', 'DONE') NOT NULL
        COMMENT '예약 상태 (READY: 대기, APPROVED: 승인, REJECTED: 거절, CANCEL: 취소, DONE: 완료)',
    ADD COLUMN decision_reason VARCHAR(500) NULL COMMENT '관리인 승인·거절·취소 사유' AFTER status,
    ADD COLUMN processed_at DATETIME(6) NULL COMMENT '관리인 또는 회원이 예약 상태를 처리한 시각' AFTER decision_reason;
