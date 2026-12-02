package com.digibank.loancredit.kafka.events;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LoanApprovedEvent {

    private String eventId;
    private String reference;
    private Long applicationId;
    private Long loanItemId;
    private Long applicantId;
    private Long accountId;
    private String contractNumber;
    private BigDecimal amount;
    private LocalDateTime timestamp;

    public LoanApprovedEvent() {
    }

    public LoanApprovedEvent(String eventId, String reference, Long applicationId, Long loanItemId,
                             Long applicantId, Long accountId, String contractNumber, BigDecimal amount) {
        this.eventId = eventId;
        this.reference = reference;
        this.applicationId = applicationId;
        this.loanItemId = loanItemId;
        this.applicantId = applicantId;
        this.accountId = accountId;
        this.contractNumber = contractNumber;
        this.amount = amount;
        this.timestamp = LocalDateTime.now();
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getLoanItemId() {
        return loanItemId;
    }

    public void setLoanItemId(Long loanItemId) {
        this.loanItemId = loanItemId;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
