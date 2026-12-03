package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import tn.esprit.bankaccount.enums.AccountType;

/** ownerId is mandatory for staff; for a CLIENT it is taken from the JWT. */
public record OpenAccountRequest(
        Long ownerId,
        @NotNull AccountType type,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}", message = "must be a 3-letter ISO currency code") String currency,
        @DecimalMin("0.00") @Digits(integer = 15, fraction = 4) BigDecimal initialDeposit) {
}
