package com.bank.cardpayment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CardRequest {
    @NotNull private Long accountId;
    @NotNull private Long clientId;
    @NotBlank private String holderName;
    @NotNull private Long cardTypeId;
    private LocalDate expiryDate;
    private BigDecimal dailyLimit;
    private BigDecimal monthlyLimit;
    private boolean onlinePaymentEnabled;
}