package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReserveFundsRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 4) BigDecimal amount,
        @NotBlank @Size(max = 100) String reference,
        @Pattern(regexp = "[A-Za-z]{3}", message = "must be a 3-letter ISO currency code") String currency,
        @Min(1) @Max(1440) Integer ttlMinutes) {
}
