package com.digibank.notification.kafka.events;

import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * Generic contract on topic "notification-requests": any DigiBank service can ask for a notification
 * without this service knowing its own events. Example payload:
 * <pre>
 * {"eventId":"9f1c...","sourceService":"transaction-service","userId":"&lt;keycloak sub&gt;",
 *  "type":"TRANSACTION","priority":"HIGH","templateCode":"TRANSACTION_COMPLETED",
 *  "variables":{"amount":"250.00","reference":"TRX-42"},"email":"client1@digibank.com"}
 * </pre>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class NotificationRequestedEvent {

    private String eventId;
    private String sourceService;
    private String userId;
    private NotificationType type;
    private NotificationPriority priority;
    private String templateCode;
    private String language;
    private Map<String, Object> variables = new HashMap<>();
    private String title;
    private String message;
    private String email;
    private String phoneNumber;
    private String deviceToken;

    public NotificationRequestedEvent() {
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getSourceService() {
        return sourceService;
    }

    public void setSourceService(String sourceService) {
        this.sourceService = sourceService;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public NotificationPriority getPriority() {
        return priority;
    }

    public void setPriority(NotificationPriority priority) {
        this.priority = priority;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getDeviceToken() {
        return deviceToken;
    }

    public void setDeviceToken(String deviceToken) {
        this.deviceToken = deviceToken;
    }
}
