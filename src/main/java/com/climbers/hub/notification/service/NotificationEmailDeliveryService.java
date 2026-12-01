package com.climbers.hub.notification.service;

import com.climbers.hub.notification.config.ReservationMailProperties;
import com.climbers.hub.notification.constant.EmailDeliveryStatus;
import com.climbers.hub.notification.domain.Notification;
import com.climbers.hub.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationEmailDeliveryService {
    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;
    private final ReservationMailProperties properties;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deliver(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId).orElse(null);
        if (notification == null || notification.getEmailStatus() != EmailDeliveryStatus.PENDING) {
            return;
        }
        if (!properties.enabled()) {
            notification.markEmailDisabled();
            return;
        }

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            if (properties.from() != null && !properties.from().isBlank()) {
                mail.setFrom(properties.from().trim());
            }
            mail.setTo(notification.getEmailRecipient());
            mail.setSubject("[Climbers’ Hub] " + notification.getTitle());
            mail.setText(notification.getMessage() + System.lineSeparator() + System.lineSeparator()
                    + "내 예약 확인하기: " + reservationUrl());
            mailSender.send(mail);
            notification.markEmailSent();
        } catch (RuntimeException exception) {
            notification.markEmailFailed(safeError(exception));
        }
    }

    private String reservationUrl() {
        String baseUrl = properties.frontendBaseUrl() == null
                ? "http://localhost:5173" : properties.frontendBaseUrl().replaceAll("/+$", "");
        return baseUrl + "/reservations";
    }

    private String safeError(RuntimeException exception) {
        String message = exception.getMessage();
        String error = exception.getClass().getSimpleName()
                + (message == null || message.isBlank() ? "" : ": " + message);
        return error.length() > 1000 ? error.substring(0, 1000) : error;
    }
}
