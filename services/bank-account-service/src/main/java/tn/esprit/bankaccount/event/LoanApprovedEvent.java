package tn.esprit.bankaccount.event;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: Loan &amp; Credit -> Bank Account (credit of the loan amount). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LoanApprovedEvent(
        Long loanId,
        Long loanItemId,
        Long applicationId,
        String reference,
        Long applicantId,
        Long userId,
        Long accountId,
        String contractNumber,
        BigDecimal amount,
        String currency) {

    public Long resolvedLoanId() {
        if (loanId != null) {
            return loanId;
        }
        if (loanItemId != null) {
            return loanItemId;
        }
        return applicationId;
    }

    public String resolvedCreditReference() {
        Long id = resolvedLoanId();
        if (id != null) {
            return "LOAN-" + id;
        }
        return reference;
    }
}
