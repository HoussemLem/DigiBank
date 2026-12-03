package com.bank.cardpayment.client;

import java.math.BigDecimal;

public record ReserveFundsRequest(BigDecimal amount, String reference, String currency, Integer ttlMinutes) {
}
