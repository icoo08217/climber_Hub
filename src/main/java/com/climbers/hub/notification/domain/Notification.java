package com.climbers.hub.notification.domain;

import com.climbers.hub.domain.BaseEntity;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.notification.constant.NotificationType;
import com.climbers.hub.notification.constant.EmailDeliveryStatus;
import com.climbers.hub.reservation.domain.Reservation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "notifications",
        indexes = @Index(name = "idx_notifications_member_read_created",
                columnList = "member_id, read_at, created_at"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long notificationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    private LocalDateTime readAt;

    private String emailRecipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailDeliveryStatus emailStatus;

    @Column(nullable = false)
    private int emailAttempts;

    private LocalDateTime emailSentAt;

    @Column(length = 1000)
    private String emailLastError;

    @Builder
    public Notification(Member member, Reservation reservation, NotificationType type,
                        String title, String message) {
        this.member = member;
        this.reservation = reservation;
        this.type = type;
        this.title = title;
        this.message = message;
        this.emailRecipient = member.getEmail();
        this.emailStatus = member.getEmail() == null || member.getEmail().isBlank()
                ? EmailDeliveryStatus.NO_EMAIL : EmailDeliveryStatus.PENDING;
    }

    public void markRead() {
        if (readAt == null) {
            readAt = LocalDateTime.now();
        }
    }

    public void markEmailSent() {
        emailAttempts++;
        emailStatus = EmailDeliveryStatus.SENT;
        emailSentAt = LocalDateTime.now();
        emailLastError = null;
    }

    public void markEmailFailed(String error) {
        emailAttempts++;
        emailStatus = EmailDeliveryStatus.FAILED;
        emailLastError = error;
    }

    public void markEmailDisabled() {
        emailStatus = EmailDeliveryStatus.DISABLED;
    }
}
