package com.digibank.notification.domain.model;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationStatus;
import com.digibank.notification.domain.enums.NotificationType;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Central entity: one notification created for one user.
 * Title and message are a rendered copy, so editing a template never rewrites old notifications.
 */
@Entity
@Table(name = "notifications",
        uniqueConstraints = @UniqueConstraint(name = "uk_notifications_idempotency_key", columnNames = "idempotency_key"),
        indexes = @Index(name = "idx_notifications_user_created", columnList = "user_id, created_at"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "message", nullable = false, length = 2000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private NotificationPriority priority = NotificationPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(name = "source_service", length = 100)
    private String sourceService;

    @Column(name = "source_event_id", length = 100)
    private String sourceEventId;

    @Column(name = "idempotency_key", nullable = false, length = 250)
    private String idempotencyKey;

    /** Optional link to the NotificationTemplate used to render title/message (template 1 -> 0..* notifications). */
    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @OneToMany(mappedBy = "notification", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("channel ASC")
    private List<NotificationDelivery> deliveries = new ArrayList<>();

    public Notification() {
    }

    public Notification(UUID userId, String title, String message, NotificationType type,
                        NotificationPriority priority, String sourceService, String sourceEventId,
                        String idempotencyKey, UUID templateId) {
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.priority = priority != null ? priority : NotificationPriority.MEDIUM;
        this.sourceService = sourceService;
        this.sourceEventId = sourceEventId;
        this.idempotencyKey = idempotencyKey;
        this.templateId = templateId;
        this.status = NotificationStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public void markAsRead() {
        if (this.readAt == null) {
            this.readAt = LocalDateTime.now();
        }
    }

    public void markAsUnread() {
        this.readAt = null;
    }

    public boolean isRead() {
        return this.readAt != null;
    }

    public boolean isCritical() {
        return this.priority == NotificationPriority.CRITICAL;
    }

    public void addDelivery(NotificationDelivery delivery) {
        delivery.setNotification(this);
        this.deliveries.add(delivery);
    }

    /**
     * Recomputes the notification status from its deliveries:
     * no delivery or all sent/delivered -> COMPLETED, all failed -> FAILED,
     * some still pending -> PROCESSING, success and failure mixed -> PARTIALLY_FAILED.
     */
    public NotificationStatus updateStatus() {
        if (deliveries.isEmpty()) {
            this.status = NotificationStatus.COMPLETED;
            return this.status;
        }
        long pending = deliveries.stream().filter(d -> d.getStatus() == DeliveryStatus.PENDING).count();
        long failed = deliveries.stream().filter(d -> d.getStatus() == DeliveryStatus.FAILED).count();
        long succeeded = deliveries.size() - pending - failed;

        if (pending > 0) {
            this.status = NotificationStatus.PROCESSING;
        } else if (failed == 0) {
            this.status = NotificationStatus.COMPLETED;
        } else if (succeeded == 0) {
            this.status = NotificationStatus.FAILED;
        } else {
            this.status = NotificationStatus.PARTIALLY_FAILED;
        }
        return this.status;
    }

    // Getters and Setters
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

    public NotificationStatus getStatus() {
        return status;
    }

    public void setStatus(NotificationStatus status) {
        this.status = status;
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

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public void setTemplateId(UUID templateId) {
        this.templateId = templateId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }

    public List<NotificationDelivery> getDeliveries() {
        return Collections.unmodifiableList(deliveries);
    }
}
