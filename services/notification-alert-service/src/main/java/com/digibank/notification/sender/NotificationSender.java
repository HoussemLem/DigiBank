package com.digibank.notification.sender;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.domain.model.NotificationDelivery;

/** One implementation per channel (Email, SMS, Push, In-app). */
public interface NotificationSender {

    NotificationChannel channel();

    /**
     * Sends the notification to delivery.getRecipient().
     *
     * @throws DeliveryException when the provider refuses or fails; isRetryable() tells whether to retry
     */
    SendResult send(Notification notification, NotificationDelivery delivery);
}
