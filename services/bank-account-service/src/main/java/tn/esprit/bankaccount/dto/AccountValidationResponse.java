package tn.esprit.bankaccount.dto;

import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.enums.AccountStatus;

/** Answer to Card &amp; Payment's "valid and active account" check (OpenFeign). */
public record AccountValidationResponse(
        Long accountId,
        Long ownerId,
        String currency,
        AccountStatus status,
        boolean active) {

    public static AccountValidationResponse from(BankAccount a) {
        return new AccountValidationResponse(a.getId(), a.getOwnerId(), a.getCurrency(), a.getStatus(),
                a.isActive());
    }
}
