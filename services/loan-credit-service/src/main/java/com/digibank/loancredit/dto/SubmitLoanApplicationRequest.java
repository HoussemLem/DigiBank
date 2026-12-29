package com.digibank.loancredit.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class SubmitLoanApplicationRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "Account ID is required")
    private Long accountId;

    @NotNull(message = "Requested amount is required")
    @DecimalMin(value = "1.0", message = "Requested amount must be at least 1")
    private BigDecimal requestedAmount;

    @NotNull(message = "Monthly income is required")
    @DecimalMin(value = "1.0", message = "Monthly income must be at least 1")
    private BigDecimal monthlyIncome;

    @Min(value = 1, message = "Duration must be at least 1 month")
    private int durationMonths;

    @NotBlank(message = "Purpose is required")
    @Size(max = 255, message = "Purpose must not exceed 255 characters")
    private String purpose;

    public SubmitLoanApplicationRequest() {
    }

    public SubmitLoanApplicationRequest(Long productId, Long accountId, BigDecimal requestedAmount,
                                        int durationMonths, String purpose) {
        this.productId = productId;
        this.accountId = accountId;
        this.requestedAmount = requestedAmount;
        this.durationMonths = durationMonths;
        this.purpose = purpose;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(BigDecimal monthlyIncome) { this.monthlyIncome = monthlyIncome; }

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
}
