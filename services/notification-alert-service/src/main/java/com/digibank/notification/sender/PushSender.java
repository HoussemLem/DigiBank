package com.digibank.notification.sender;

import com.digibank.notification.domain.enums.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PushSender extends SimulatedProviderSender {

    public PushSender(@Value("${notification.sender.failure-rate:0.0}") double failureRate) {
        super(failureRate);
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.PUSH;
    }

    @Override
    protected void validateRecipient(String recipient) {
        if (recipient == null || recipient.isBlank() || recipient.length() < 10) {
            throw DeliveryException.permanent("Invalid push device token");
        }
    }
}
