package com.climbers.hub.notification.service;

import com.climbers.hub.notification.constant.NotificationType;
import com.climbers.hub.notification.domain.Notification;
import com.climbers.hub.notification.dto.NotificationDto;
import com.climbers.hub.notification.repository.NotificationRepository;
import com.climbers.hub.notification.event.NotificationEmailQueuedEvent;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.domain.Reservation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy년 M월 d일");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void notifyReservationProcessed(Reservation reservation) {
        NotificationType type = switch (reservation.getStatus()) {
            case APPROVED -> NotificationType.RESERVATION_APPROVED;
            case REJECTED -> NotificationType.RESERVATION_REJECTED;
            case CANCEL -> NotificationType.RESERVATION_CANCELLED;
            default -> throw new IllegalArgumentException("알림을 만들 수 없는 예약 상태입니다.");
        };
        String title = switch (reservation.getStatus()) {
            case APPROVED -> "예약이 승인되었어요";
            case REJECTED -> "예약이 거절되었어요";
            case CANCEL -> "예약이 취소되었어요";
            default -> throw new IllegalArgumentException("알림을 만들 수 없는 예약 상태입니다.");
        };
        String message = buildMessage(reservation);
        Notification notification = notificationRepository.save(Notification.builder()
                .member(reservation.getMember())
                .reservation(reservation)
                .type(type)
                .title(title)
                .message(message)
                .build());
        eventPublisher.publishEvent(new NotificationEmailQueuedEvent(notification.getNotificationId()));
    }

    @Transactional(readOnly = true)
    public NotificationDto.NotificationListResponse getMine(Long memberId) {
        var notifications = notificationRepository.findAllForMember(memberId).stream()
                .map(NotificationDto.NotificationResponse::from)
                .toList();
        return new NotificationDto.NotificationListResponse(
                notifications, notificationRepository.countByMember_MemberIdAndReadAtIsNull(memberId));
    }

    @Transactional(readOnly = true)
    public NotificationDto.UnreadCountResponse getUnreadCount(Long memberId) {
        return new NotificationDto.UnreadCountResponse(
                notificationRepository.countByMember_MemberIdAndReadAtIsNull(memberId));
    }

    @Transactional
    public NotificationDto.NotificationResponse markRead(Long memberId, Long notificationId) {
        Notification notification = notificationRepository
                .findByNotificationIdAndMember_MemberId(notificationId, memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다."));
        notification.markRead();
        return NotificationDto.NotificationResponse.from(notification);
    }

    @Transactional
    public void markAllRead(Long memberId) {
        notificationRepository.findAllByMember_MemberIdAndReadAtIsNull(memberId)
                .forEach(Notification::markRead);
    }

    private String buildMessage(Reservation reservation) {
        var slot = reservation.getTimeSlot();
        String statusText = switch (reservation.getStatus()) {
            case APPROVED -> "승인되었습니다.";
            case REJECTED -> "거절되었습니다.";
            case CANCEL -> "관리인에 의해 취소되었습니다.";
            default -> throw new IllegalArgumentException("알림을 만들 수 없는 예약 상태입니다.");
        };
        String message = "%s · %s %s~%s 예약이 %s".formatted(
                slot.getGym().getName(), reservation.getReservationDate().format(DATE),
                slot.getStartTime().format(TIME), slot.getEndTime().format(TIME), statusText);
        if (reservation.getDecisionReason() != null) {
            message += " 사유: " + reservation.getDecisionReason();
        }
        return message;
    }
}
