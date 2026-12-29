package com.digibank.notification.dto;

import com.digibank.notification.domain.model.BankingAlert;
import java.time.LocalDateTime;
import java.util.UUID;

public record BankingAlertResponse(UUID id, String sourceEventId, String sourceService, String category,
                                   String title, String description, String severity, String status,
                                   Long accountId, UUID clientUserId, UUID assignedTo, String resolutionNote,
                                   LocalDateTime createdAt, LocalDateTime acknowledgedAt, LocalDateTime resolvedAt,
                                   LocalDateTime escalatedAt) {
    public BankingAlertResponse(BankingAlert a) {
        this(a.getId(), a.getSourceEventId(), a.getSourceService(), a.getCategory(), a.getTitle(), a.getDescription(),
                a.getSeverity().name(), a.getStatus().name(), a.getAccountId(), a.getClientUserId(), a.getAssignedTo(),
                a.getResolutionNote(), a.getCreatedAt(), a.getAcknowledgedAt(), a.getResolvedAt(), a.getEscalatedAt());
    }
}
