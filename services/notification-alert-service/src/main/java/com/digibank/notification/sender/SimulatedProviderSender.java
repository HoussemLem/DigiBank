package com.digibank.notification.sender;

import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.domain.model.NotificationDelivery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Base class for the external channels. No real provider (SMTP, SMS gateway, FCM) runs in the
 * local stack, so sending is logged and acknowledged. notification.sender.failure-rate (0.0 - 1.0)
 * simulates provider outages to exercise the retry mechanism.
 */
public abstract class SimulatedProviderSender implements NotificationSender {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    private final double failureRate;

    protected SimulatedProviderSender(double failureRate) {
        this.failureRate = Math.max(0.0, Math.min(1.0, failureRate));
    }

    @Override
    public SendResult send(Notification notification, NotificationDelivery delivery) {
        validateRecipient(delivery.getRecipient());
        if (failureRate > 0 && ThreadLocalRandom.current().nextDouble() < failureRate) {
            throw DeliveryException.temporary(channel() + " provider unavailable (simulated outage)");
        }
        String providerMessageId = channel().name().toLowerCase() + "-" + UUID.randomUUID();
        log.info("[{}] notification={} to={} title=\"{}\" providerMessageId={}",
                channel(), notification.getId(), mask(delivery.getRecipient()),
                notification.getTitle(), providerMessageId);
        return SendResult.sent(providerMessageId);
    }

    /** Throws a permanent DeliveryException when the address cannot be used on this channel. */
    protected abstract void validateRecipient(String recipient);

    static String mask(String value) {
        if (value == null || value.length() <= 4) {
            return "****";
        }
        return value.substring(0, 2) + "****" + value.substring(value.length() - 2);
    }
}
