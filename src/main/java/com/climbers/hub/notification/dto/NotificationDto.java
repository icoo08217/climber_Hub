package com.climbers.hub.notification.dto;

import com.climbers.hub.notification.domain.Notification;

import java.time.LocalDateTime;
import java.util.List;

public final class NotificationDto {
    private NotificationDto() {
    }

    public record NotificationResponse(Long notificationId, String type, String title, String message,
                                       boolean read, LocalDateTime readAt, LocalDateTime createdAt,
                                       Long reservationId, Long gymId) {
        public static NotificationResponse from(Notification notification) {
            return new NotificationResponse(notification.getNotificationId(), notification.getType().name(),
                    notification.getTitle(), notification.getMessage(), notification.getReadAt() != null,
                    notification.getReadAt(), notification.getCreatedAt(),
                    notification.getReservation().getReservationId(),
                    notification.getReservation().getTimeSlot().getGym().getGymId());
        }
    }

    public record NotificationListResponse(List<NotificationResponse> notifications, long unreadCount) {
    }

    public record UnreadCountResponse(long unreadCount) {
    }
}
