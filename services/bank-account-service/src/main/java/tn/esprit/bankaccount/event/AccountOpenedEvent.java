package tn.esprit.bankaccount.event;

import java.time.Instant;

import tn.esprit.bankaccount.enums.AccountType;

/** Published on topic app.kafka.topics.account-opened (consumed by Card &amp; Payment). */
public record AccountOpenedEvent(
        Long accountId,
        String accountNumber,
        Long ownerId,
        AccountType type,
        String currency,
        Instant openedAt) {
}
