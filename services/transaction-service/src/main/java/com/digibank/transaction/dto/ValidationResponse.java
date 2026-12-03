package com.digibank.transaction.dto;

import com.digibank.transaction.domain.model.TransferValidation;
import com.digibank.transaction.domain.enums.ValidationType;

import java.time.LocalDateTime;

public record ValidationResponse(Long id, ValidationType checkType, boolean passed, String reason, LocalDateTime validatedAt) {
    public static ValidationResponse from(TransferValidation v) {
        return new ValidationResponse(v.getId(), v.getCheckType(), v.isPassed(), v.getReason(), v.getValidatedAt());
    }
}
