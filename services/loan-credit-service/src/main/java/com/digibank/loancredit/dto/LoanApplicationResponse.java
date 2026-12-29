package com.digibank.loancredit.dto;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.domain.model.LoanApplication;
import com.digibank.loancredit.domain.model.LoanProduct;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LoanApplicationResponse {

    private Long id;
    private Long productId;
    private String productCode;
    private String productName;
    private BigDecimal interestRate;
    private Long applicantId;
    private Long accountId;
    private Long previousApplicationId;
    private BigDecimal requestedAmount;
    private BigDecimal declaredMonthlyIncome;
    private int durationMonths;
    private String purpose;
    private BigDecimal monthlyPayment;
    private ApplicationStatus status;
    private LocalDateTime submittedAt;
    private LocalDateTime decidedAt;

    public LoanApplicationResponse() {
    }

    public LoanApplicationResponse(LoanApplication application, LoanProduct product) {
        this.id = application.getId();
        this.productId = application.getProductId();
        this.applicantId = application.getApplicantId();
        this.accountId = application.getAccountId();
        this.previousApplicationId = application.getPreviousApplicationId();
        this.requestedAmount = application.getRequestedAmount();
        this.declaredMonthlyIncome = application.getDeclaredMonthlyIncome();
        this.durationMonths = application.getDurationMonths();
        this.purpose = application.getPurpose();
        this.monthlyPayment = application.getMonthlyPayment();
        this.status = application.getStatus();
        this.submittedAt = application.getSubmittedAt();
        this.decidedAt = application.getDecidedAt();
        if (product != null) {
            this.productCode = product.getCode();
            this.productName = product.getName();
            this.interestRate = product.getInterestRate();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate;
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

    public Long getPreviousApplicationId() {
        return previousApplicationId;
    }

    public void setPreviousApplicationId(Long previousApplicationId) {
        this.previousApplicationId = previousApplicationId;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

    public BigDecimal getDeclaredMonthlyIncome() { return declaredMonthlyIncome; }
    public void setDeclaredMonthlyIncome(BigDecimal declaredMonthlyIncome) { this.declaredMonthlyIncome = declaredMonthlyIncome; }

    public int getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(int durationMonths) {
        this.durationMonths = durationMonths;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public BigDecimal getMonthlyPayment() {
        return monthlyPayment;
    }

    public void setMonthlyPayment(BigDecimal monthlyPayment) {
        this.monthlyPayment = monthlyPayment;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }
}
