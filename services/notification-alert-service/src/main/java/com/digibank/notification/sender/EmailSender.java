package com.digibank.notification.sender;

import com.digibank.notification.domain.enums.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class EmailSender extends SimulatedProviderSender {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public EmailSender(@Value("${notification.sender.failure-rate:0.0}") double failureRate) {
        super(failureRate);
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    protected void validateRecipient(String recipient) {
        if (recipient == null || !EMAIL.matcher(recipient).matches()) {
            throw DeliveryException.permanent("Invalid email address");
        }
    }
}
