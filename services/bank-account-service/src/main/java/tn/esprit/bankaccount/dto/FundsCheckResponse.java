package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;

/** Answer to the Transaction service's balance pre-check (OpenFeign). */
public record FundsCheckResponse(
        Long accountId,
        String currency,
        BigDecimal requestedAmount,
        BigDecimal availableBalance,
        boolean accountActive,
        boolean sufficient) {
}
