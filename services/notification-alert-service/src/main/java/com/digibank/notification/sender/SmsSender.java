package com.digibank.notification.sender;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.domain.model.NotificationDelivery;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class SmsSender extends SimulatedProviderSender {

    public static final int MAX_SMS_LENGTH = 160;
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{8,15}$");

    public SmsSender(@Value("${notification.sender.failure-rate:0.0}") double failureRate) {
        super(failureRate);
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.SMS;
    }

    @Override
    public SendResult send(Notification notification, NotificationDelivery delivery) {
        String text = toSmsText(notification.getTitle(), notification.getMessage());
        log.debug("[SMS] {} characters to send", text.length());
        return super.send(notification, delivery);
    }

    @Override
    protected void validateRecipient(String recipient) {
        if (recipient == null || !PHONE.matcher(recipient).matches()) {
            throw DeliveryException.permanent("Invalid phone number");
        }
    }

    /** "title: message", cut to one SMS (160 characters). */
    static String toSmsText(String title, String message) {
        String text = title + ": " + message;
        return text.length() <= MAX_SMS_LENGTH ? text : text.substring(0, MAX_SMS_LENGTH - 3) + "...";
    }
}
