package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateTemplateRequest {

    @NotBlank(message = "code is required")
    @Size(max = 50, message = "code must be at most 50 characters")
    @Pattern(regexp = "^[A-Z0-9_]+$", message = "code must be UPPER_SNAKE_CASE, e.g. PAYMENT_SUCCESS")
    private String code;

    @NotNull(message = "notificationType is required")
    private NotificationType notificationType;

    @NotNull(message = "channel is required")
    private NotificationChannel channel;

    @NotBlank(message = "subject is required")
    @Size(max = 200, message = "subject must be at most 200 characters")
    private String subject;

    @NotBlank(message = "body is required")
    @Size(max = 2000, message = "body must be at most 2000 characters")
    private String body;

    @NotBlank(message = "language is required")
    @Size(min = 2, max = 5, message = "language must be 2 to 5 characters, e.g. fr or en")
    private String language;

    private boolean active = true;

    public CreateTemplateRequest() {
    }

    public CreateTemplateRequest(String code, NotificationType notificationType, NotificationChannel channel,
                                 String subject, String body, String language, boolean active) {
        this.code = code;
        this.notificationType = notificationType;
        this.channel = channel;
        this.subject = subject;
        this.body = body;
        this.language = language;
        this.active = active;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
