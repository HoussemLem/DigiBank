package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;
import java.time.Instant;

import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.EntryType;

public record LedgerEntryResponse(
        Long id,
        Long accountId,
        String reference,
        EntryType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        Instant createdAt) {

    public static LedgerEntryResponse from(LedgerEntry e) {
        return new LedgerEntryResponse(e.getId(), e.getAccount().getId(), e.getReference(), e.getType(),
                e.getAmount(), e.getBalanceAfter(), e.getCreatedAt());
    }
}
