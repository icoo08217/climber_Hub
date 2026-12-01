ALTER TABLE notifications
    ADD COLUMN email_recipient VARCHAR(255) NULL COMMENT '발송 대상 이메일 주소' AFTER message,
    ADD COLUMN email_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        COMMENT '이메일 발송 상태 (PENDING, SENT, FAILED, NO_EMAIL, DISABLED)' AFTER email_recipient,
    ADD COLUMN email_attempts INT NOT NULL DEFAULT 0 COMMENT '이메일 발송 시도 횟수' AFTER email_status,
    ADD COLUMN email_sent_at DATETIME(6) NULL COMMENT '이메일 발송 성공 시각' AFTER email_attempts,
    ADD COLUMN email_last_error VARCHAR(1000) NULL COMMENT '마지막 이메일 발송 오류' AFTER email_sent_at;

UPDATE notifications notification
JOIN members member ON member.member_id = notification.member_id
SET notification.email_recipient = member.email,
    notification.email_status = CASE
        WHEN member.email IS NULL OR TRIM(member.email) = '' THEN 'NO_EMAIL'
        ELSE 'DISABLED'
    END;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notifications_email_status CHECK (
        email_status IN ('PENDING', 'SENT', 'FAILED', 'NO_EMAIL', 'DISABLED')
    );
