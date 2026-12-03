package tn.esprit.bankaccount.dto;

import java.math.BigDecimal;
import java.time.Instant;

import tn.esprit.bankaccount.entity.FundsReservation;
import tn.esprit.bankaccount.enums.ReservationStatus;

public record ReservationResponse(
        Long id,
        String reference,
        Long accountId,
        BigDecimal amount,
        String currency,
        ReservationStatus status,
        Instant createdAt,
        Instant expiresAt) {

    public static ReservationResponse from(FundsReservation r) {
        return new ReservationResponse(r.getId(), r.getReference(), r.getAccount().getId(), r.getAmount(),
                r.getCurrency(), r.getStatus(), r.getCreatedAt(), r.getExpiresAt());
    }
}
