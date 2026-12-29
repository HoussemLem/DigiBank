package com.digibank.transaction.client;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** What Transfer needs from Bank Account: id, balance, availableBalance and status (e.g. ACTIVE, FROZEN, CLOSED). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountDto(Long id, BigDecimal balance, BigDecimal availableBalance, String status, Long ownerId) {

    public AccountDto(Long id, BigDecimal balance, String status) {
        this(id, balance, balance, status, null);
    }

    public AccountDto(Long id, BigDecimal balance, BigDecimal availableBalance, String status) {
        this(id, balance, availableBalance, status, null);
    }

    public BigDecimal effectiveBalance() {
        return availableBalance != null ? availableBalance : balance;
    }
}
