package com.bank.cardpayment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class LimitsRequest {
    @NotNull @PositiveOrZero private BigDecimal dailyLimit;
    @NotNull @PositiveOrZero private BigDecimal monthlyLimit;
}