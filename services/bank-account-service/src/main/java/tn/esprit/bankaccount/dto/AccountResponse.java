package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;
import java.time.Instant;

import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.AccountType;

public record AccountResponse(
        Long id,
        String accountNumber,
        Long ownerId,
        AccountType type,
        BigDecimal balance,
        BigDecimal reservedAmount,
        BigDecimal availableBalance,
        String currency,
        AccountStatus status,
        Instant openedAt,
        Instant closedAt) {

    public static AccountResponse from(BankAccount a) {
        return new AccountResponse(a.getId(), a.getAccountNumber(), a.getOwnerId(), a.getType(),
                a.getBalance(), a.getReservedAmount(), a.getAvailableBalance(), a.getCurrency(),
                a.getStatus(), a.getOpenedAt(), a.getClosedAt());
    }
}
