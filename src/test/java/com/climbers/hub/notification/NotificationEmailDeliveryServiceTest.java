package com.climbers.hub.notification;

import com.climbers.hub.member.domain.Member;
import com.climbers.hub.notification.config.ReservationMailProperties;
import com.climbers.hub.notification.constant.EmailDeliveryStatus;
import com.climbers.hub.notification.constant.NotificationType;
import com.climbers.hub.notification.domain.Notification;
import com.climbers.hub.notification.repository.NotificationRepository;
import com.climbers.hub.notification.service.NotificationEmailDeliveryService;
import com.climbers.hub.reservation.domain.Reservation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationEmailDeliveryServiceTest {
    @Mock NotificationRepository notificationRepository;
    @Mock JavaMailSender mailSender;

    @Test
    void sendsPendingNotificationAndMarksItSent() {
        Notification notification = notification("member@example.com");
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));
        NotificationEmailDeliveryService service = service(true);

        service.deliver(1L);

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly("member@example.com");
        assertThat(mail.getValue().getSubject()).contains("예약이 승인되었습니다");
        assertThat(mail.getValue().getText()).contains("http://localhost:5173/reservations");
        assertThat(notification.getEmailStatus()).isEqualTo(EmailDeliveryStatus.SENT);
        assertThat(notification.getEmailAttempts()).isEqualTo(1);
        assertThat(notification.getEmailSentAt()).isNotNull();
    }

    @Test
    void recordsFailureWithoutThrowing() {
        Notification notification = notification("member@example.com");
        when(notificationRepository.findById(2L)).thenReturn(Optional.of(notification));
        doThrow(new MailSendException("SMTP 연결 실패")).when(mailSender)
                .send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));

        service(true).deliver(2L);

        assertThat(notification.getEmailStatus()).isEqualTo(EmailDeliveryStatus.FAILED);
        assertThat(notification.getEmailAttempts()).isEqualTo(1);
        assertThat(notification.getEmailLastError()).contains("SMTP 연결 실패");
    }

    @Test
    void skipsSendingWhenMailIsDisabledOrMemberHasNoEmail() {
        Notification disabled = notification("member@example.com");
        Notification noEmail = notification(null);
        when(notificationRepository.findById(3L)).thenReturn(Optional.of(disabled));
        when(notificationRepository.findById(4L)).thenReturn(Optional.of(noEmail));

        service(false).deliver(3L);
        service(true).deliver(4L);

        verify(mailSender, never()).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
        assertThat(disabled.getEmailStatus()).isEqualTo(EmailDeliveryStatus.DISABLED);
        assertThat(noEmail.getEmailStatus()).isEqualTo(EmailDeliveryStatus.NO_EMAIL);
    }

    private NotificationEmailDeliveryService service(boolean enabled) {
        return new NotificationEmailDeliveryService(notificationRepository, mailSender,
                new ReservationMailProperties(enabled, "noreply@example.com", "http://localhost:5173/"));
    }

    private Notification notification(String email) {
        Member member = Member.builder()
                .loginId("member").name("회원").email(email).password("not-used").build();
        return Notification.builder()
                .member(member)
                .reservation(org.mockito.Mockito.mock(Reservation.class))
                .type(NotificationType.RESERVATION_APPROVED)
                .title("예약이 승인되었습니다")
                .message("암장 예약이 승인되었습니다.")
                .build();
    }
}
