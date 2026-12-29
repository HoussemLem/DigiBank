package com.digibank.notification.domain.model;

import com.digibank.notification.domain.enums.AlertSeverity;
import com.digibank.notification.domain.enums.AlertStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/** Staff case generated from a risk signal, separate from customer notification delivery. */
@Entity
@Table(name = "banking_alerts", indexes = {
        @Index(name = "idx_banking_alerts_status_created", columnList = "status, created_at"),
        @Index(name = "idx_banking_alerts_account", columnList = "account_id")
})
public class BankingAlert {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "source_event_id", unique = true, length = 120)
    private String sourceEventId;
    @Column(name = "source_service", nullable = false, length = 100)
    private String sourceService;
    @Column(name = "category", nullable = false, length = 40)
    private String category;
    @Column(name = "title", nullable = false, length = 180)
    private String title;
    @Column(name = "description", nullable = false, length = 2000)
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private AlertSeverity severity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private AlertStatus status = AlertStatus.OPEN;
    @Column(name = "account_id")
    private Long accountId;
    @Column(name = "client_user_id")
    private UUID clientUserId;
    @Column(name = "assigned_to")
    private UUID assignedTo;
    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;
    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
    @Column(name = "escalated_at")
    private LocalDateTime escalatedAt;

    public BankingAlert() { }
    public BankingAlert(String sourceEventId, String sourceService, String category, String title,
                        String description, AlertSeverity severity, Long accountId, UUID clientUserId) {
        this.sourceEventId = sourceEventId; this.sourceService = sourceService; this.category = category;
        this.title = title; this.description = description; this.severity = severity;
        this.accountId = accountId; this.clientUserId = clientUserId; this.status = AlertStatus.OPEN;
        this.createdAt = LocalDateTime.now();
    }
    public void acknowledge(UUID agentId) {
        if (status == AlertStatus.RESOLVED) throw new IllegalStateException("Resolved alerts cannot be acknowledged.");
        status = AlertStatus.ACKNOWLEDGED; assignedTo = agentId;
        if (acknowledgedAt == null) acknowledgedAt = LocalDateTime.now();
    }
    public void resolve(UUID agentId, String note) {
        if (note == null || note.isBlank()) throw new IllegalArgumentException("A resolution note is required.");
        status = AlertStatus.RESOLVED; assignedTo = agentId; resolutionNote = note.trim(); resolvedAt = LocalDateTime.now();
    }
    public void reopen() { status = AlertStatus.OPEN; resolvedAt = null; resolutionNote = null; }
    public void escalate() {
        if (status == AlertStatus.RESOLVED || escalatedAt != null) return;
        severity = switch (severity) {
            case LOW -> AlertSeverity.MEDIUM;
            case MEDIUM -> AlertSeverity.HIGH;
            case HIGH -> AlertSeverity.CRITICAL;
            case CRITICAL -> AlertSeverity.CRITICAL;
        };
        escalatedAt = LocalDateTime.now();
    }
    public void updateDetails(String category, String title, String description, AlertSeverity severity, Long accountId, UUID clientUserId) {
        if (status == AlertStatus.RESOLVED) throw new IllegalStateException("Reopen a resolved alert before editing it.");
        this.category = category.trim(); this.title = title.trim(); this.description = description.trim();
        this.severity = severity; this.accountId = accountId; this.clientUserId = clientUserId;
    }
    public UUID getId() { return id; }
    public String getSourceEventId() { return sourceEventId; }
    public String getSourceService() { return sourceService; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public AlertSeverity getSeverity() { return severity; }
    public AlertStatus getStatus() { return status; }
    public Long getAccountId() { return accountId; }
    public UUID getClientUserId() { return clientUserId; }
    public UUID getAssignedTo() { return assignedTo; }
    public String getResolutionNote() { return resolutionNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public LocalDateTime getEscalatedAt() { return escalatedAt; }
}
