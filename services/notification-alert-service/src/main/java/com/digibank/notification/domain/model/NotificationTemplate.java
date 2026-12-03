package com.digibank.notification.domain.model;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import jakarta.persistence.*;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reusable message model, e.g. code PAYMENT_SUCCESS. Placeholders use the {{name}} syntax.
 * One template per (code, channel, language); changing subject or body increments the version.
 */
@Entity
@Table(name = "notification_templates",
        uniqueConstraints = @UniqueConstraint(name = "uk_template_code_channel_language",
                columnNames = {"code", "channel", "language"}))
public class NotificationTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.-]+)\\s*}}");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 30)
    private NotificationType notificationType;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "body", nullable = false, length = 2000)
    private String body;

    @Column(name = "language", nullable = false, length = 5)
    private String language;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    @Column(name = "version", nullable = false)
    private Integer version = 1;

    public NotificationTemplate() {
    }

    public NotificationTemplate(String code, NotificationType notificationType, NotificationChannel channel,
                                String subject, String body, String language, boolean active) {
        this.code = code;
        this.notificationType = notificationType;
        this.channel = channel;
        this.subject = subject;
        this.body = body;
        this.language = language;
        this.active = active;
        this.version = 1;
    }

    /** Replaces every {{name}} with its value. Unknown placeholders are left as they are. */
    public RenderedMessage render(Map<String, ?> variables) {
        return new RenderedMessage(replace(subject, variables), replace(body, variables));
    }

    public void activate() {
        this.active = Boolean.TRUE;
    }

    public void deactivate() {
        this.active = Boolean.FALSE;
    }

    /** Updates the content; the version only moves when subject or body really change. */
    public void updateContent(String newSubject, String newBody) {
        boolean changed = !Objects.equals(this.subject, newSubject) || !Objects.equals(this.body, newBody);
        this.subject = newSubject;
        this.body = newBody;
        if (changed) {
            this.version = (this.version == null ? 1 : this.version) + 1;
        }
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    private static String replace(String text, Map<String, ?> variables) {
        if (text == null || variables == null || variables.isEmpty()) {
            return text;
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = variables.get(key);
            String replacement = value != null ? value.toString() : matcher.group(0);
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    // Getters and Setters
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

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
