package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import jakarta.validation.constraints.NotNull;

public class PreferenceRequest {

    @NotNull(message = "notificationType is required")
    private NotificationType notificationType;

    @NotNull(message = "channel is required")
    private NotificationChannel channel;

    @NotNull(message = "enabled is required")
    private Boolean enabled;

    public PreferenceRequest() {
    }

    public PreferenceRequest(NotificationType notificationType, NotificationChannel channel, Boolean enabled) {
        this.notificationType = notificationType;
        this.channel = channel;
        this.enabled = enabled;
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

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
