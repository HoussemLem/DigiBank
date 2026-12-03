package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;

import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.enums.AccountStatus;

public record BalanceResponse(
        Long accountId,
        String currency,
        BigDecimal balance,
        BigDecimal reservedAmount,
        BigDecimal availableBalance,
        AccountStatus status) {

    public static BalanceResponse from(BankAccount a) {
        return new BalanceResponse(a.getId(), a.getCurrency(), a.getBalance(), a.getReservedAmount(),
                a.getAvailableBalance(), a.getStatus());
    }
}
