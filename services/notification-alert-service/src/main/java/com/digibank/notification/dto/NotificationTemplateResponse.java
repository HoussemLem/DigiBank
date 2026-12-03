package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationTemplate;

import java.util.UUID;

public class NotificationTemplateResponse {

    private UUID id;
    private String code;
    private NotificationType notificationType;
    private NotificationChannel channel;
    private String subject;
    private String body;
    private String language;
    private boolean active;
    private Integer version;

    public NotificationTemplateResponse() {
    }

    public NotificationTemplateResponse(NotificationTemplate template) {
        this.id = template.getId();
        this.code = template.getCode();
        this.notificationType = template.getNotificationType();
        this.channel = template.getChannel();
        this.subject = template.getSubject();
        this.body = template.getBody();
        this.language = template.getLanguage();
        this.active = template.isActive();
        this.version = template.getVersion();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
