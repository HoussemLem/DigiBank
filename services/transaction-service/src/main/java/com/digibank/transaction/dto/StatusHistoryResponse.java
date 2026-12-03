package com.digibank.transaction.dto;

import com.digibank.transaction.domain.model.TransferStatusHistory;
import com.digibank.transaction.domain.enums.TransferStatus;

import java.time.LocalDateTime;

public record StatusHistoryResponse(Long id, TransferStatus oldStatus, TransferStatus newStatus, String comment, LocalDateTime changeDate) {
    public static StatusHistoryResponse from(TransferStatusHistory h) {
        return new StatusHistoryResponse(h.getId(), h.getOldStatus(), h.getNewStatus(), h.getComment(), h.getChangeDate());
    }
}
