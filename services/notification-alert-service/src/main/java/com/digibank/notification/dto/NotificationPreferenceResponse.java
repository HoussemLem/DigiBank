package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationPreference;

import java.time.LocalDateTime;
import java.util.UUID;

public class NotificationPreferenceResponse {

    private UUID id;
    private UUID userId;
    private NotificationType notificationType;
    private NotificationChannel channel;
    private boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public NotificationPreferenceResponse() {
    }

    public NotificationPreferenceResponse(NotificationPreference preference) {
        this.id = preference.getId();
        this.userId = preference.getUserId();
        this.notificationType = preference.getNotificationType();
        this.channel = preference.getChannel();
        this.enabled = preference.isEnabled();
        this.createdAt = preference.getCreatedAt();
        this.updatedAt = preference.getUpdatedAt();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public NotificationType getNotificationType() {
        return notificationType;
    }

    public void setNotificationType(NotificationType notificationType) {
        this.notificationType = notificationType;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public void setChannel(NotificationChannel channel) {
        this.channel = channel;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
