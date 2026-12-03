package tn.esprit.bankaccount.event;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: Loan &amp; Credit -> Bank Account (credit of the loan amount). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LoanApprovedEvent(Long loanId, Long userId, Long accountId, BigDecimal amount, String currency) {
}
