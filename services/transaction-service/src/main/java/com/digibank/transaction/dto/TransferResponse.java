package com.digibank.transaction.dto;

import com.digibank.transaction.domain.model.Transfer;
import com.digibank.transaction.domain.enums.TransferStatus;
import com.digibank.transaction.domain.enums.TransferType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferResponse(
        Long id,
        String reference,
        Long sourceAccountId,
        Long targetAccountId,
        String clientId,
        BigDecimal amount,
        String currency,
        String description,
        TransferType type,
        TransferStatus status,
        LocalDateTime createdAt,
        LocalDateTime completedAt
) {
    public static TransferResponse from(Transfer t) {
        return new TransferResponse(t.getId(), t.getReference(), t.getSourceAccountId(), t.getTargetAccountId(),
                t.getClientId(), t.getAmount(), t.getCurrency(), t.getDescription(), t.getType(), t.getStatus(),
                t.getCreatedAt(), t.getCompletedAt());
    }
}
