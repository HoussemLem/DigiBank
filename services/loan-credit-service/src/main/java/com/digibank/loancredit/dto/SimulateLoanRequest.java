package com.digibank.loancredit.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class SimulateLoanRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.0", message = "Amount must be at least 1")
    @JsonAlias({"requestedAmount"})
    private BigDecimal amount;

    @Min(value = 1, message = "Duration must be at least 1 month")
    private int durationMonths;

    public SimulateLoanRequest() {
    }

    public SimulateLoanRequest(Long productId, BigDecimal amount, int durationMonths) {
        this.productId = productId;
        this.amount = amount;
        this.durationMonths = durationMonths;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public int getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(int durationMonths) {
        this.durationMonths = durationMonths;
    }
}
