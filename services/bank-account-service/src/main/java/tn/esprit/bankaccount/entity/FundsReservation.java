package tn.esprit.bankaccount.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tn.esprit.bankaccount.enums.ReservationStatus;

/** Funds put on hold (card payment, saga step). The reference is globally unique. */
@Entity
@Table(name = "funds_reservations",
        indexes = {
                @Index(name = "idx_reservation_account", columnList = "account_id"),
                @Index(name = "idx_reservation_status_expiry", columnList = "status, expires_at")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FundsReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private BankAccount account;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public static FundsReservation create(BankAccount account, String reference, BigDecimal amount,
                                          Instant expiresAt) {
        FundsReservation r = new FundsReservation();
        r.account = account;
        r.reference = reference;
        r.amount = amount;
        r.currency = account.getCurrency();
        r.status = ReservationStatus.RESERVED;
        r.createdAt = Instant.now();
        r.expiresAt = expiresAt;
        return r;
    }

    public boolean isExpired(Instant now) {
        return expiresAt.isBefore(now);
    }

    public void markCaptured() {
        this.status = ReservationStatus.CAPTURED;
    }

    public void markReleased() {
        this.status = ReservationStatus.RELEASED;
    }
}
