package com.digibank.loancredit.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ReapplyLoanApplicationRequest {

    @NotNull(message = "Previous application ID is required")
    private Long previousApplicationId;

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

    public ReapplyLoanApplicationRequest() {
    }

    public ReapplyLoanApplicationRequest(Long previousApplicationId, BigDecimal requestedAmount,
                                         int durationMonths, String purpose) {
        this.previousApplicationId = previousApplicationId;
        this.requestedAmount = requestedAmount;
        this.durationMonths = durationMonths;
        this.purpose = purpose;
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
