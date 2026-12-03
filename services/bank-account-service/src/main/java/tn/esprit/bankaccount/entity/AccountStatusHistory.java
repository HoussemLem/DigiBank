package tn.esprit.bankaccount.entity;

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
import tn.esprit.bankaccount.enums.AccountStatus;

/** Audit trail of every status change. changedBy = user id, or 0 for the system (Kafka events, jobs). */
@Entity
@Table(name = "account_status_history",
        indexes = @Index(name = "idx_status_history_account", columnList = "account_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private BankAccount account;

    /** Null for the very first entry (account creation). */
    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", length = 20)
    private AccountStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private AccountStatus newStatus;

    @Column(length = 255)
    private String reason;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    public static AccountStatusHistory of(BankAccount account, AccountStatus oldStatus, AccountStatus newStatus,
                                          String reason, Long changedBy) {
        AccountStatusHistory h = new AccountStatusHistory();
        h.account = account;
        h.oldStatus = oldStatus;
        h.newStatus = newStatus;
        h.reason = reason != null && reason.length() > 255 ? reason.substring(0, 255) : reason;
        h.changedBy = changedBy;
        h.changedAt = Instant.now();
        return h;
    }
}
