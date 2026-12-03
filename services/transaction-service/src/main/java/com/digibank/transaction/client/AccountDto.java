package com.digibank.transaction.client;

import java.math.BigDecimal;

/** What Transfer needs from Bank Account: id, balance and status (e.g. ACTIVE, BLOCKED, CLOSED). */
public record AccountDto(Long id, BigDecimal balance, String status) {}
