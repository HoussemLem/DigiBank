package com.digibank.transaction.dto;

import jakarta.validation.constraints.*;
import com.digibank.transaction.domain.enums.TransferType;

import java.math.BigDecimal;

/** Body of POST /api/transfers and PUT /api/transfers/{id}. */
public record TransferRequest(
        @NotNull(message = "sourceAccountId is required") Long sourceAccountId,
        @NotNull(message = "targetAccountId is required") Long targetAccountId,
        @NotBlank(message = "clientId is required") String clientId,
        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.001", message = "amount must be greater than 0") BigDecimal amount,
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter code, e.g. TND") String currency,
        @Size(max = 255) String description,
        @NotNull(message = "type is required (INTERNAL_TRANSFER or EXTERNAL_TRANSFER)") TransferType type
) {}
