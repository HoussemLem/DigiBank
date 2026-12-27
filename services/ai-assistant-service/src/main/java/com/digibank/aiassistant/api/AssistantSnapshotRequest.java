package com.digibank.aiassistant.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** A compact, authenticated client's banking snapshot used to generate in-app insights. */
public record AssistantSnapshotRequest(
        @NotNull @DecimalMin(value = "0.0") BigDecimal availableBalance,
        @Min(0) int accountCount,
        @Min(0) int activeAccountCount,
        @Min(0) int openLoanApplications,
        @Min(0) int unreadNotifications,
        String currency,
        @NotNull @DecimalMin(value = "0.0") BigDecimal last30DayDebits,
        @NotNull @DecimalMin(value = "0.0") BigDecimal last30DayCredits,
        String question
) {
}
