package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;

import java.util.UUID;

/**
 * One cell of the user's settings matrix (type x channel): the value really applied,
 * and whether it comes from a saved preference or from the default.
 */
public class EffectivePreferenceResponse {

    private NotificationType notificationType;
    private NotificationChannel channel;
    private boolean enabled;
    private boolean explicit;
    private UUID preferenceId;

    public EffectivePreferenceResponse() {
    }

    public EffectivePreferenceResponse(NotificationType notificationType, NotificationChannel channel,
                                       boolean enabled, boolean explicit, UUID preferenceId) {
        this.notificationType = notificationType;
        this.channel = channel;
        this.enabled = enabled;
        this.explicit = explicit;
        this.preferenceId = preferenceId;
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

    public boolean isExplicit() {
        return explicit;
    }

    public void setExplicit(boolean explicit) {
        this.explicit = explicit;
    }

    public UUID getPreferenceId() {
        return preferenceId;
    }

    public void setPreferenceId(UUID preferenceId) {
        this.preferenceId = preferenceId;
    }
}
