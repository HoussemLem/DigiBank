package com.digibank.loancredit.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class CreateLoanProductRequest {

    @NotBlank(message = "Product code is required")
    @Size(max = 50, message = "Code must be at most 50 characters")
    private String code;

    @NotBlank(message = "Product name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;

    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Interest rate must be >= 0")
    @DecimalMax(value = "100.0", inclusive = true, message = "Interest rate must be <= 100")
    private BigDecimal interestRate;

    @NotNull(message = "Minimum amount is required")
    @DecimalMin(value = "1.0", message = "Minimum amount must be at least 1")
    private BigDecimal minAmount;

    @NotNull(message = "Maximum amount is required")
    @DecimalMin(value = "1.0", message = "Maximum amount must be at least 1")
    private BigDecimal maxAmount;

    @Min(value = 1, message = "Minimum duration must be at least 1 month")
    private int minDurationMonths;

    @Min(value = 1, message = "Maximum duration must be at least 1 month")
    private int maxDurationMonths;

    private boolean active = true;

    public CreateLoanProductRequest() {
    }

    public CreateLoanProductRequest(String code, String name, BigDecimal interestRate, BigDecimal minAmount,
                                    BigDecimal maxAmount, int minDurationMonths, int maxDurationMonths, boolean active) {
        this.code = code;
        this.name = name;
        this.interestRate = interestRate;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.minDurationMonths = minDurationMonths;
        this.maxDurationMonths = maxDurationMonths;
        this.active = active;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(BigDecimal minAmount) {
        this.minAmount = minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(BigDecimal maxAmount) {
        this.maxAmount = maxAmount;
    }

    public int getMinDurationMonths() {
        return minDurationMonths;
    }

    public void setMinDurationMonths(int minDurationMonths) {
        this.minDurationMonths = minDurationMonths;
    }

    public int getMaxDurationMonths() {
        return maxDurationMonths;
    }

    public void setMaxDurationMonths(int maxDurationMonths) {
        this.maxDurationMonths = maxDurationMonths;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
