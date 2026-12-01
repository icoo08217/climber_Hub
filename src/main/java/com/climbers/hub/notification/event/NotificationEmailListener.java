package com.climbers.hub.notification.event;

import com.climbers.hub.notification.service.NotificationEmailDeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEmailListener {
    private final NotificationEmailDeliveryService deliveryService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEmailQueued(NotificationEmailQueuedEvent event) {
        try {
            deliveryService.deliver(event.notificationId());
        } catch (RuntimeException exception) {
            log.error("Notification email delivery failed after commit. notificationId={}",
                    event.notificationId(), exception);
        }
    }
}
