package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Input of the orchestrator, used by the REST API and by the Kafka consumer.
 * Either templateCode (+ variables) or title + message must be given.
 * email / phoneNumber / deviceToken are the recipient addresses: a channel without an address is skipped.
 */
public class CreateNotificationRequest {

    @NotNull(message = "userId is required")
    private UUID userId;

    @NotNull(message = "type is required")
    private NotificationType type;

    private NotificationPriority priority = NotificationPriority.MEDIUM;

    @Size(max = 50, message = "templateCode must be at most 50 characters")
    private String templateCode;

    @Size(max = 5, message = "language must be at most 5 characters")
    private String language;

    private Map<String, Object> variables = new HashMap<>();

    @Size(max = 200, message = "title must be at most 200 characters")
    private String title;

    @Size(max = 2000, message = "message must be at most 2000 characters")
    private String message;

    @Size(max = 100, message = "sourceService must be at most 100 characters")
    private String sourceService;

    @Size(max = 100, message = "sourceEventId must be at most 100 characters")
    private String sourceEventId;

    @Email(message = "email must be a valid address")
    private String email;

    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "phoneNumber must contain 8 to 15 digits")
    private String phoneNumber;

    @Size(max = 255, message = "deviceToken must be at most 255 characters")
    private String deviceToken;

    public CreateNotificationRequest() {
    }

    public CreateNotificationRequest(UUID userId, NotificationType type, NotificationPriority priority,
                                     String templateCode, Map<String, Object> variables) {
        this.userId = userId;
        this.type = type;
        this.priority = priority;
        this.templateCode = templateCode;
        this.variables = variables != null ? variables : new HashMap<>();
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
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

    public String getSourceService() {
        return sourceService;
    }

    public void setSourceService(String sourceService) {
        this.sourceService = sourceService;
    }

    public String getSourceEventId() {
        return sourceEventId;
    }

    public void setSourceEventId(String sourceEventId) {
        this.sourceEventId = sourceEventId;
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
