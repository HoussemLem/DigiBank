package com.digibank.notification.domain.model;

/** Result of NotificationTemplate.render(): the title and message to copy into a Notification. */
public record RenderedMessage(String subject, String body) {
}
