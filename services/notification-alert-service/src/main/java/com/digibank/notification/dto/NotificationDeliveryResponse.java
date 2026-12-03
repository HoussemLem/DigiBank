package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.model.NotificationDelivery;

import java.time.LocalDateTime;
import java.util.UUID;

public class NotificationDeliveryResponse {

    private UUID id;
    private UUID notificationId;
    private NotificationChannel channel;
    private String recipient;
    private DeliveryStatus status;
    private int attemptsCount;
    private int maxAttempts;
    private LocalDateTime lastAttemptAt;
    private LocalDateTime nextRetryAt;
    private String providerMessageId;
    private LocalDateTime deliveredAt;
    private String lastError;

    public NotificationDeliveryResponse() {
    }

    public NotificationDeliveryResponse(NotificationDelivery delivery) {
        this.id = delivery.getId();
        this.notificationId = delivery.getNotificationId();
        this.channel = delivery.getChannel();
        this.recipient = delivery.getRecipient();
        this.status = delivery.getStatus();
        this.attemptsCount = delivery.getAttemptsCount();
        this.maxAttempts = delivery.getMaxAttempts();
        this.lastAttemptAt = delivery.getLastAttemptAt();
        this.nextRetryAt = delivery.getNextRetryAt();
        this.providerMessageId = delivery.getProviderMessageId();
        this.deliveredAt = delivery.getDeliveredAt();
        this.lastError = delivery.getLastError();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(UUID notificationId) {
        this.notificationId = notificationId;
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
