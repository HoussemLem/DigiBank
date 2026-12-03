package com.digibank.transaction.client;

import java.math.BigDecimal;

/** Body sent to Bank Account to debit / credit an account. reference = idempotency key. */
public record MovementRequest(BigDecimal amount, String reference, String description) {}
