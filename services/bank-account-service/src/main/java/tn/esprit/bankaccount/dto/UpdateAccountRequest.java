package tn.esprit.bankaccount.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.bankaccount.enums.AccountType;

public record UpdateAccountRequest(@NotNull AccountType type) {
}
