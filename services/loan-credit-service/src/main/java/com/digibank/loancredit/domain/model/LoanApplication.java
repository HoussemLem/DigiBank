package com.digibank.loancredit.domain.model;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "previous_application_id")
    private Long previousApplicationId;

    @Column(name = "requested_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "declared_monthly_income", precision = 15, scale = 2)
    private BigDecimal declaredMonthlyIncome;

    @Column(name = "duration_months", nullable = false)
    private int durationMonths;

    @Column(name = "purpose", length = 255)
    private String purpose;

    @Column(name = "monthly_payment", precision = 15, scale = 2)
    private BigDecimal monthlyPayment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    public LoanApplication() {
    }

    public LoanApplication(Long productId, Long applicantId, Long accountId, Long previousApplicationId,
                           BigDecimal requestedAmount, int durationMonths, String purpose) {
        this.productId = productId;
        this.applicantId = applicantId;
        this.accountId = accountId;
        this.previousApplicationId = previousApplicationId;
        this.requestedAmount = requestedAmount;
        this.durationMonths = durationMonths;
        this.purpose = purpose;
        this.status = ApplicationStatus.SUBMITTED;
        this.submittedAt = LocalDateTime.now();
    }

    public void submit() {
        this.status = ApplicationStatus.SUBMITTED;
        this.submittedAt = LocalDateTime.now();
    }

    public void startReview() {
        if (this.status != ApplicationStatus.SUBMITTED) {
            throw new IllegalStateException("Only SUBMITTED applications can be put under review. Current status: " + this.status);
        }
        this.status = ApplicationStatus.UNDER_REVIEW;
    }

    public void approve(Long agentId) {
        if (this.status != ApplicationStatus.SUBMITTED && this.status != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Cannot approve an application with status: " + this.status);
        }
        this.status = ApplicationStatus.APPROVED;
        this.decidedAt = LocalDateTime.now();
    }

    public void reject(Long agentId, String reason) {
        if (this.status != ApplicationStatus.SUBMITTED && this.status != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Cannot reject an application with status: " + this.status);
        }
        this.status = ApplicationStatus.REJECTED;
        this.decidedAt = LocalDateTime.now();
    }

    public void withdraw() {
        if (this.status != ApplicationStatus.SUBMITTED && this.status != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Cannot withdraw an application with status: " + this.status);
        }
        this.status = ApplicationStatus.WITHDRAWN;
        this.decidedAt = LocalDateTime.now();
    }

    public void markIneligible() {
        this.status = ApplicationStatus.INELIGIBLE;
        this.decidedAt = LocalDateTime.now();
    }

    // Getters and Setters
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

    public BigDecimal getDeclaredMonthlyIncome() { return declaredMonthlyIncome; }
    public void setDeclaredMonthlyIncome(BigDecimal declaredMonthlyIncome) { this.declaredMonthlyIncome = declaredMonthlyIncome; }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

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
