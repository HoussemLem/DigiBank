package com.digibank.notification.dto;

import com.digibank.notification.domain.enums.AlertSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record UpdateBankingAlertRequest(
        @NotBlank @Size(max = 40) String category,
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull AlertSeverity severity,
        Long accountId,
        UUID clientUserId) { }
