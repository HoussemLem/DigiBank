package com.digibank.notification.sender;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.domain.model.NotificationDelivery;
import org.springframework.stereotype.Component;

/**
 * In-app channel: the notification row itself is what the React app reads
 * (GET /api/notifications/my), so storing it means it is delivered.
 */
@Component
public class InAppSender implements NotificationSender {

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public SendResult send(Notification notification, NotificationDelivery delivery) {
        return SendResult.delivered("in-app-" + notification.getId());
    }
}
