package com.digibank.notification.domain;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.model.NotificationDelivery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class NotificationDeliveryTest {

    private NotificationDelivery newDelivery(int maxAttempts) {
        return new NotificationDelivery(NotificationChannel.EMAIL, "client1@digibank.com", maxAttempts);
    }

    @Test
    @DisplayName("send() counts the attempt and clears the retry date")
    void sendRegistersAttempt() {
        NotificationDelivery d = newDelivery(3);
        d.send();
        assertEquals(1, d.getAttemptsCount());
        assertNotNull(d.getLastAttemptAt());
        assertNull(d.getNextRetryAt());
    }

    @Test
    @DisplayName("Retry delay doubles at each attempt (exponential backoff)")
    void scheduleRetryUsesExponentialBackoff() {
        NotificationDelivery d = newDelivery(5);
        Duration base = Duration.ofSeconds(30);

        d.send();
        d.markAsFailed("timeout");
        assertTrue(d.scheduleRetry(base));
        assertEquals(DeliveryStatus.PENDING, d.getStatus());
        long firstDelay = Duration.between(LocalDateTime.now(), d.getNextRetryAt()).toSeconds();
        assertTrue(firstDelay >= 28 && firstDelay <= 30, "first retry after ~30s, was " + firstDelay);

        d.setNextRetryAt(LocalDateTime.now().minusSeconds(1));
        d.send();
        d.markAsFailed("timeout");
        assertTrue(d.scheduleRetry(base));
        long secondDelay = Duration.between(LocalDateTime.now(), d.getNextRetryAt()).toSeconds();
        assertTrue(secondDelay >= 58 && secondDelay <= 60, "second retry after ~60s, was " + secondDelay);
        assertEquals("timeout", d.getLastError());
    }

    @Test
    @DisplayName("No retry once maxAttempts is reached: the delivery stays FAILED")
    void noRetryAfterMaxAttempts() {
        NotificationDelivery d = newDelivery(1);
        d.send();
        d.markAsFailed("provider down");
        assertFalse(d.scheduleRetry(Duration.ofSeconds(30)));
        assertEquals(DeliveryStatus.FAILED, d.getStatus());
        assertThrows(IllegalStateException.class, d::send);
    }

    @Test
    @DisplayName("requeue() grants one more attempt to a FAILED delivery")
    void requeueGrantsOneMoreAttempt() {
        NotificationDelivery d = newDelivery(1);
        d.send();
        d.markAsFailed("provider down");

        d.requeue();

        assertEquals(DeliveryStatus.PENDING, d.getStatus());
        assertEquals(2, d.getMaxAttempts());
        assertTrue(d.canRetry());
        d.send();
        assertEquals(2, d.getAttemptsCount());
    }

    @Test
    @DisplayName("Only FAILED deliveries can be requeued, and a FAILED one cannot be marked delivered")
    void invalidTransitionsAreRejected() {
        NotificationDelivery pending = newDelivery(3);
        assertThrows(IllegalStateException.class, pending::requeue);

        NotificationDelivery failed = newDelivery(1);
        failed.send();
        failed.markAsFailed("x");
        assertThrows(IllegalStateException.class, failed::markAsDelivered);
    }

    @Test
    @DisplayName("markAsSent then markAsDelivered keeps the provider id and sets deliveredAt")
    void sentThenDelivered() {
        NotificationDelivery d = newDelivery(3);
        d.send();
        d.markAsSent("email-123");
        assertEquals(DeliveryStatus.SENT, d.getStatus());
        d.markAsDelivered();
        assertEquals(DeliveryStatus.DELIVERED, d.getStatus());
        assertEquals("email-123", d.getProviderMessageId());
        assertNotNull(d.getDeliveredAt());
    }
}
