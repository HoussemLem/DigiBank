package com.digibank.transaction.service;

import java.math.BigDecimal;

/** Published only after both account movements have succeeded. */
public record TransferCompletedEvent(String reference, Long recipientUserId, BigDecimal amount, String currency) { }
