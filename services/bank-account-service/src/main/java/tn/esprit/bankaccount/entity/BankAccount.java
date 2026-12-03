package tn.esprit.bankaccount.entity;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.http.HttpStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.exception.BusinessRuleException;
import tn.esprit.bankaccount.exception.InsufficientFundsException;

/**
 * Aggregate root. All balance rules live here so they cannot be bypassed by a service.
 * available balance = balance - reservedAmount.
 */
@Entity
@Table(name = "bank_accounts",
        indexes = @Index(name = "idx_bank_accounts_owner", columnList = "owner_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BankAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false, unique = true, length = 34)
    private String accountNumber;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountType type;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(name = "reserved_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal reservedAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    /** Optimistic locking, on top of the pessimistic lock used by the operations service. */
    @Version
    private Long version;

    public static BankAccount create(String accountNumber, Long ownerId, AccountType type, String currency) {
        BankAccount account = new BankAccount();
        account.accountNumber = accountNumber;
        account.ownerId = ownerId;
        account.type = type;
        account.currency = currency;
        account.open();
        return account;
    }

    public BigDecimal getAvailableBalance() {
        return balance.subtract(reservedAmount);
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    // ---------------------------------------------------------------- lifecycle

    public void open() {
        this.status = AccountStatus.ACTIVE;
        this.openedAt = Instant.now();
    }

    public void freeze() {
        if (status != AccountStatus.ACTIVE) {
            throw BusinessRuleException.conflict("Only an ACTIVE account can be frozen (current: " + status + ")");
        }
        status = AccountStatus.FROZEN;
    }

    public void unfreeze() {
        if (status != AccountStatus.FROZEN) {
            throw BusinessRuleException.conflict("Only a FROZEN account can be unfrozen (current: " + status + ")");
        }
        status = AccountStatus.ACTIVE;
    }

    public void close() {
        if (status == AccountStatus.CLOSED) {
            throw BusinessRuleException.conflict("Account is already closed");
        }
        if (balance.signum() != 0 || reservedAmount.signum() != 0) {
            throw BusinessRuleException.conflict(
                    "Account can only be closed with a zero balance and no pending reservation");
        }
        status = AccountStatus.CLOSED;
        closedAt = Instant.now();
    }

    public void changeType(AccountType newType) {
        if (!isActive()) {
            throw BusinessRuleException.conflict("Only an ACTIVE account can be updated (current: " + status + ")");
        }
        this.type = newType;
    }

    // ------------------------------------------------------------------- money

    /** Debit is allowed on ACTIVE accounts and cannot touch reserved funds. */
    public void debit(BigDecimal amount) {
        requirePositive(amount);
        requireActive("debit");
        if (getAvailableBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient available balance: " + getAvailableBalance()
                    + " " + currency + " available, " + amount + " requested");
        }
        balance = balance.subtract(amount);
    }

    /** Incoming money is accepted on ACTIVE and FROZEN accounts, never on CLOSED ones. */
    public void credit(BigDecimal amount) {
        requirePositive(amount);
        if (status == AccountStatus.CLOSED) {
            throw BusinessRuleException.conflict("Cannot credit a CLOSED account");
        }
        balance = balance.add(amount);
    }

    public void reserveFunds(BigDecimal amount) {
        requirePositive(amount);
        requireActive("reserve funds on");
        if (getAvailableBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient available balance to reserve " + amount
                    + " " + currency + " (available: " + getAvailableBalance() + ")");
        }
        reservedAmount = reservedAmount.add(amount);
    }

    /** Turns a reservation into a real debit. */
    public void captureFunds(BigDecimal amount) {
        requirePositive(amount);
        if (reservedAmount.compareTo(amount) < 0 || balance.compareTo(amount) < 0) {
            throw BusinessRuleException.conflict("Reserved amount is lower than the amount to capture");
        }
        reservedAmount = reservedAmount.subtract(amount);
        balance = balance.subtract(amount);
    }

    public void releaseFunds(BigDecimal amount) {
        requirePositive(amount);
        if (reservedAmount.compareTo(amount) < 0) {
            throw BusinessRuleException.conflict("Reserved amount is lower than the amount to release");
        }
        reservedAmount = reservedAmount.subtract(amount);
    }

    private void requireActive(String action) {
        if (!isActive()) {
            throw BusinessRuleException.conflict("Cannot " + action + " an account that is " + status);
        }
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessRuleException(HttpStatus.BAD_REQUEST, "Amount must be strictly positive");
        }
    }
}
