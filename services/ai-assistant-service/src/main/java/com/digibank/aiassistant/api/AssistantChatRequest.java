package com.digibank.aiassistant.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record AssistantChatRequest(
        @NotBlank @Size(max = 2000) String message,
        @Valid ChatContext context,
        @Size(max = 12) List<@Valid ChatTurn> history
) {
    public record ChatContext(
            BigDecimal availableBalance,
            Integer accountCount,
            Integer activeAccountCount,
            Integer openLoanApplications,
            Integer unreadNotifications,
            String currency,
            BigDecimal last30DayDebits,
            BigDecimal last30DayCredits
    ) {}

    public record ChatTurn(@NotBlank String role, @NotBlank @Size(max = 2000) String content) {}
}
