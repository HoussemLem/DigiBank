package tn.esprit.bankaccount.dto;

import java.time.Instant;

import tn.esprit.bankaccount.entity.AccountStatusHistory;
import tn.esprit.bankaccount.enums.AccountStatus;

public record StatusHistoryResponse(
        Long id,
        Long accountId,
        AccountStatus oldStatus,
        AccountStatus newStatus,
        String reason,
        Long changedBy,
        Instant changedAt) {

    public static StatusHistoryResponse from(AccountStatusHistory h) {
        return new StatusHistoryResponse(h.getId(), h.getAccount().getId(), h.getOldStatus(), h.getNewStatus(),
                h.getReason(), h.getChangedBy(), h.getChangedAt());
    }
}
