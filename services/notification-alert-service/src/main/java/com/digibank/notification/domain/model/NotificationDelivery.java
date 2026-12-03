package com.digibank.notification.domain.model;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationChannel;
import jakarta.persistence.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Sending of one notification on one channel, with its retry state kept inline
 * (replaces the former DeliveryAttempt entity).
 * Status meaning: PENDING = waiting for a (re)try, SENT/DELIVERED = success, FAILED = gave up.
 */
@Entity
@Table(name = "notification_deliveries",
        uniqueConstraints = @UniqueConstraint(name = "uk_delivery_notification_channel",
                columnNames = {"notification_id", "channel"}),
        indexes = @Index(name = "idx_deliveries_status_next_retry", columnList = "status, next_retry_at"))
public class NotificationDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(name = "recipient", nullable = false, length = 255)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeliveryStatus status = DeliveryStatus.PENDING;

    @Column(name = "attempts_count", nullable = false)
    private int attemptsCount = 0;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts = 3;

    @Column(name = "last_attempt_at")
    private LocalDateTime lastAttemptAt;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "provider_message_id", length = 150)
    private String providerMessageId;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    public NotificationDelivery() {
    }

    public NotificationDelivery(NotificationChannel channel, String recipient, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        this.channel = channel;
        this.recipient = recipient;
        this.maxAttempts = maxAttempts;
        this.status = DeliveryStatus.PENDING;
        this.attemptsCount = 0;
        this.nextRetryAt = LocalDateTime.now();
    }

    /** Registers a new sending attempt. The channel sender is called right after. */
    public void send() {
        if (this.status != DeliveryStatus.PENDING) {
            throw new IllegalStateException("Only PENDING deliveries can be sent. Current status: " + this.status);
        }
        if (this.attemptsCount >= this.maxAttempts) {
            throw new IllegalStateException("Maximum attempts (" + maxAttempts + ") already reached for delivery " + id);
        }
        this.attemptsCount++;
        this.lastAttemptAt = LocalDateTime.now();
        this.nextRetryAt = null;
    }

    public void markAsSent(String providerMessageId) {
        this.status = DeliveryStatus.SENT;
        this.providerMessageId = providerMessageId;
        this.lastError = null;
        this.nextRetryAt = null;
    }

    public void markAsDelivered() {
        if (this.status == DeliveryStatus.FAILED) {
            throw new IllegalStateException("A FAILED delivery cannot be marked as delivered.");
        }
        this.status = DeliveryStatus.DELIVERED;
        this.deliveredAt = LocalDateTime.now();
        this.lastError = null;
        this.nextRetryAt = null;
    }

    public void markAsFailed(String error) {
        this.status = DeliveryStatus.FAILED;
        this.lastError = truncate(error, 1000);
        this.nextRetryAt = null;
    }

    public boolean canRetry() {
        return this.attemptsCount < this.maxAttempts;
    }

    /**
     * Puts a failed delivery back to PENDING with exponential backoff:
     * nextRetryAt = now + baseDelay * 2^(attemptsCount - 1).
     *
     * @return false when no attempt is left (the delivery stays FAILED)
     */
    public boolean scheduleRetry(Duration baseDelay) {
        if (!canRetry()) {
            return false;
        }
        long factor = 1L << Math.max(0, Math.min(attemptsCount - 1, 20));
        this.status = DeliveryStatus.PENDING;
        this.nextRetryAt = LocalDateTime.now().plus(baseDelay.multipliedBy(factor));
        return true;
    }

    /** Manual retry by an administrator: grants one more attempt to a FAILED delivery, due now. */
    public void requeue() {
        if (this.status != DeliveryStatus.FAILED) {
            throw new IllegalStateException("Only FAILED deliveries can be requeued. Current status: " + this.status);
        }
        this.maxAttempts = Math.max(this.maxAttempts, this.attemptsCount + 1);
        this.status = DeliveryStatus.PENDING;
        this.nextRetryAt = LocalDateTime.now();
    }

    public UUID getNotificationId() {
        return notification != null ? notification.getId() : null;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Notification getNotification() {
        return notification;
    }

    void setNotification(Notification notification) {
        this.notification = notification;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public void setChannel(NotificationChannel channel) {
        this.channel = channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public int getAttemptsCount() {
        return attemptsCount;
    }

    public void setAttemptsCount(int attemptsCount) {
        this.attemptsCount = attemptsCount;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public LocalDateTime getLastAttemptAt() {
        return lastAttemptAt;
    }

    public void setLastAttemptAt(LocalDateTime lastAttemptAt) {
        this.lastAttemptAt = lastAttemptAt;
    }

    public LocalDateTime getNextRetryAt() {
        return nextRetryAt;
    }

    public void setNextRetryAt(LocalDateTime nextRetryAt) {
        this.nextRetryAt = nextRetryAt;
    }

    public String getProviderMessageId() {
        return providerMessageId;
    }

    public void setProviderMessageId(String providerMessageId) {
        this.providerMessageId = providerMessageId;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(LocalDateTime deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }
}
