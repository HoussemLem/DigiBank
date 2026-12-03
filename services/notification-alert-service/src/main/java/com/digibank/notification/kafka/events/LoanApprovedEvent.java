package com.digibank.notification.kafka.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Published by loan-credit-service on topic "loan-approved".
 * applicantId is read as text because loan-credit-service uses numeric ids while this service uses UUIDs.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoanApprovedEvent {

    private String eventId;
    private String reference;
    private Long applicationId;
    private Long loanItemId;
    private String applicantId;
    private Long accountId;
    private String contractNumber;
    private BigDecimal amount;

    public LoanApprovedEvent() {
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

    public String getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(String applicantId) {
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
}
