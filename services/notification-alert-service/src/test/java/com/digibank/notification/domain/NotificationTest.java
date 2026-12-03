package com.digibank.notification.domain;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationStatus;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.domain.model.NotificationDelivery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NotificationTest {

    private Notification newNotification() {
        return new Notification(UUID.randomUUID(), "Title", "Message", NotificationType.PAYMENT,
                NotificationPriority.MEDIUM, "card-payment-service", "evt-1", "card-payment-service:evt-1", null);
    }

    private NotificationDelivery delivery(Notification n, NotificationChannel channel) {
        NotificationDelivery d = new NotificationDelivery(channel, "recipient-" + channel, 1);
        n.addDelivery(d);
        return d;
    }

    @Test
    @DisplayName("No delivery at all -> COMPLETED (nothing to send)")
    void noDeliveryIsCompleted() {
        Notification n = newNotification();
        assertEquals(NotificationStatus.COMPLETED, n.updateStatus());
    }

    @Test
    @DisplayName("A pending delivery -> PROCESSING")
    void pendingIsProcessing() {
        Notification n = newNotification();
        delivery(n, NotificationChannel.IN_APP).markAsDelivered();
        delivery(n, NotificationChannel.EMAIL);
        assertEquals(NotificationStatus.PROCESSING, n.updateStatus());
    }

    @Test
    @DisplayName("All sent or delivered -> COMPLETED")
    void allSucceededIsCompleted() {
        Notification n = newNotification();
        delivery(n, NotificationChannel.IN_APP).markAsDelivered();
        delivery(n, NotificationChannel.EMAIL).markAsSent("email-1");
        assertEquals(NotificationStatus.COMPLETED, n.updateStatus());
    }

    @Test
    @DisplayName("Success and failure mixed -> PARTIALLY_FAILED; all failed -> FAILED")
    void failuresAreAggregated() {
        Notification mixed = newNotification();
        delivery(mixed, NotificationChannel.IN_APP).markAsDelivered();
        delivery(mixed, NotificationChannel.SMS).markAsFailed("bad number");
        assertEquals(NotificationStatus.PARTIALLY_FAILED, mixed.updateStatus());

        Notification allFailed = newNotification();
        delivery(allFailed, NotificationChannel.SMS).markAsFailed("bad number");
        delivery(allFailed, NotificationChannel.EMAIL).markAsFailed("bad address");
        assertEquals(NotificationStatus.FAILED, allFailed.updateStatus());
    }

    @Test
    @DisplayName("markAsRead keeps the first read date; markAsUnread clears it")
    void readAndUnread() {
        Notification n = newNotification();
        assertFalse(n.isRead());
        n.markAsRead();
        var firstRead = n.getReadAt();
        n.markAsRead();
        assertEquals(firstRead, n.getReadAt());
        n.markAsUnread();
        assertNull(n.getReadAt());
    }
}
