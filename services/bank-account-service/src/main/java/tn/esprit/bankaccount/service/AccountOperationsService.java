package tn.esprit.bankaccount.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.bankaccount.dto.AccountResponse;
import tn.esprit.bankaccount.dto.LedgerEntryResponse;
import tn.esprit.bankaccount.dto.ReservationResponse;
import tn.esprit.bankaccount.entity.AccountStatusHistory;
import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.entity.FundsReservation;
import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.EntryType;
import tn.esprit.bankaccount.enums.ReservationStatus;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.exception.BusinessRuleException;
import tn.esprit.bankaccount.exception.ResourceNotFoundException;
import tn.esprit.bankaccount.repository.AccountStatusHistoryRepository;
import tn.esprit.bankaccount.repository.BankAccountRepository;
import tn.esprit.bankaccount.repository.FundsReservationRepository;
import tn.esprit.bankaccount.repository.LedgerEntryRepository;
import tn.esprit.bankaccount.security.CurrentUser;

/**
 * Advanced business logic: debit / credit, reserve -> capture / release, freeze / unfreeze / close.
 * Every method takes a row lock on the account, is idempotent on its reference, and writes the ledger / history.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountOperationsService {

    static final String USER_STATUS_REASON = "USER_STATUS: ";

    private final BankAccountRepository accounts;
    private final LedgerEntryRepository ledger;
    private final FundsReservationRepository reservations;
    private final AccountStatusHistoryRepository history;

    @Value("${app.reservation.default-ttl-minutes:15}")
    private int defaultTtlMinutes;

    @Value("${app.account.daily-debit-limit:20000}")
    private BigDecimal dailyDebitLimit;

    @Value("${app.account.savings-minimum-balance:100}")
    private BigDecimal savingsMinimumBalance;

    // ------------------------------------------------------------ debit / credit

    @Transactional
    public LedgerEntryResponse debit(Long accountId, BigDecimal amount, String reference, String currency) {
        BankAccount account = lock(accountId);
        return LedgerEntryResponse.from(applyEntry(account, EntryType.DEBIT, amount, reference, currency));
    }

    @Transactional
    public LedgerEntryResponse credit(Long accountId, BigDecimal amount, String reference, String currency) {
        BankAccount account = lock(accountId);
        return LedgerEntryResponse.from(applyEntry(account, EntryType.CREDIT, amount, reference, currency));
    }

    private LedgerEntry applyEntry(BankAccount account, EntryType type, BigDecimal amount,
                                   String reference, String currency) {
        Optional<LedgerEntry> existing =
                ledger.findByAccountIdAndReferenceAndType(account.getId(), reference, type);
        if (existing.isPresent()) {
            if (existing.get().getAmount().compareTo(amount) != 0) {
                throw BusinessRuleException.conflict(
                        "Reference '" + reference + "' was already used with a different amount");
            }
            log.info("Replay of {} {} on account {}: returning the original entry", type, reference, account.getId());
            return existing.get();
        }
        checkCurrency(account, currency);
        if (type == EntryType.DEBIT) {
            enforceDebitRules(account, amount);
            account.debit(amount);
        } else {
            account.credit(amount);
        }
        return ledger.save(LedgerEntry.of(account, reference, type, amount));
    }

    // ------------------------------------------------ reserve -> capture / release

    @Transactional
    public ReservationResponse reserveFunds(Long accountId, BigDecimal amount, String reference,
                                            String currency, Integer ttlMinutes) {
        BankAccount account = lock(accountId);

        Optional<FundsReservation> existing = reservations.findByReference(reference);
        if (existing.isPresent()) {
            FundsReservation r = existing.get();
            if (!r.getAccount().getId().equals(accountId) || r.getAmount().compareTo(amount) != 0) {
                throw BusinessRuleException.conflict(
                        "Reference '" + reference + "' already used by another reservation");
            }
            return ReservationResponse.from(r);
        }
        checkCurrency(account, currency);
        enforceDebitRules(account, amount);
        account.reserveFunds(amount);
        int ttl = ttlMinutes != null ? ttlMinutes : defaultTtlMinutes;
        Instant expiresAt = Instant.now().plus(Duration.ofMinutes(ttl));
        return ReservationResponse.from(reservations.save(FundsReservation.create(account, reference, amount, expiresAt)));
    }

    /** Reserved funds become a real DEBIT (card payment confirmed). Idempotent. */
    @Transactional
    public LedgerEntryResponse captureFunds(String reference) {
        FundsReservation reservation = reservations.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation '" + reference + "' not found"));
        BankAccount account = lock(reservation.getAccount().getId());

        switch (reservation.getStatus()) {
            case CAPTURED -> {
                LedgerEntry entry = ledger
                        .findByAccountIdAndReferenceAndType(account.getId(), reference, EntryType.DEBIT)
                        .orElseThrow(() -> new IllegalStateException("Captured reservation without ledger entry"));
                return LedgerEntryResponse.from(entry);
            }
            case RELEASED -> throw BusinessRuleException.conflict("Reservation '" + reference + "' was released");
            default -> {
                // RESERVED
            }
        }
        if (reservation.isExpired(Instant.now())) {
            throw BusinessRuleException.conflict("Reservation '" + reference + "' has expired");
        }
        account.captureFunds(reservation.getAmount());
        reservation.markCaptured();
        return LedgerEntryResponse.from(
                ledger.save(LedgerEntry.of(account, reference, EntryType.DEBIT, reservation.getAmount())));
    }

    /** Gives the reserved funds back (payment failed, expired, cancelled). Idempotent. */
    @Transactional
    public ReservationResponse releaseFunds(String reference) {
        FundsReservation reservation = reservations.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation '" + reference + "' not found"));
        BankAccount account = lock(reservation.getAccount().getId());

        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            return ReservationResponse.from(reservation);
        }
        if (reservation.getStatus() == ReservationStatus.CAPTURED) {
            throw BusinessRuleException.conflict("Reservation '" + reference + "' was already captured");
        }
        account.releaseFunds(reservation.getAmount());
        reservation.markReleased();
        return ReservationResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public List<String> findExpiredReservationReferences() {
        return reservations.findByStatusAndExpiresAtBefore(ReservationStatus.RESERVED, Instant.now()).stream()
                .map(FundsReservation::getReference).toList();
    }

    // ------------------------------------------------- freeze / unfreeze / close

    @Transactional
    public AccountResponse freeze(Long accountId, String reason, Long actor) {
        BankAccount account = lock(accountId);
        AccountStatus old = account.getStatus();
        account.freeze();
        recordTransition(account, old, reason, actor);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse unfreeze(Long accountId, String reason, Long actor) {
        BankAccount account = lock(accountId);
        AccountStatus old = account.getStatus();
        account.unfreeze();
        recordTransition(account, old, reason, actor);
        return AccountResponse.from(account);
    }

    /** "Delete" of the CRUD: a soft close, only with a zero balance and no pending reservation. */
    @Transactional
    public AccountResponse close(Long accountId, String reason, Long actor) {
        BankAccount account = lock(accountId);
        AccountStatus old = account.getStatus();
        account.close();
        recordTransition(account, old, reason, actor);
        return AccountResponse.from(account);
    }

    // --------------------------------------------- reactions to Kafka events

    /** UserStatusChanged to SUSPENDED / BLOCKED / DISABLED: freeze every ACTIVE account of the user. */
    @Transactional
    public void freezeAccountsOfUser(Long userId, String userStatus) {
        for (BankAccount a : accounts.findByOwnerIdAndStatus(userId, AccountStatus.ACTIVE)) {
            BankAccount locked = lock(a.getId());
            if (locked.isActive()) {
                locked.freeze();
                recordTransition(locked, AccountStatus.ACTIVE, USER_STATUS_REASON + userStatus,
                        CurrentUser.SYSTEM_ID);
            }
        }
    }

    /** UserStatusChanged back to ACTIVE: only unfreezes accounts that WE froze because of the user status. */
    @Transactional
    public void unfreezeAccountsOfUser(Long userId) {
        for (BankAccount a : accounts.findByOwnerIdAndStatus(userId, AccountStatus.FROZEN)) {
            boolean frozenForUserStatus = history.findFirstByAccountIdOrderByChangedAtDescIdDesc(a.getId())
                    .map(h -> h.getReason() != null && h.getReason().startsWith(USER_STATUS_REASON))
                    .orElse(false);
            if (frozenForUserStatus) {
                BankAccount locked = lock(a.getId());
                if (locked.getStatus() == AccountStatus.FROZEN) {
                    locked.unfreeze();
                    recordTransition(locked, AccountStatus.FROZEN, USER_STATUS_REASON + "ACTIVE",
                            CurrentUser.SYSTEM_ID);
                }
            }
        }
    }

    /** AnomalyDetected: HIGH / CRITICAL freezes the account, lower severities are only logged. */
    @Transactional
    public void flagAnomaly(Long accountId, String severity, String description) {
        BankAccount account = accounts.findByIdForUpdate(accountId).orElse(null);
        if (account == null) {
            log.warn("AnomalyDetected for unknown account {}", accountId);
            return;
        }
        boolean severe = severity != null
                && (severity.equalsIgnoreCase("HIGH") || severity.equalsIgnoreCase("CRITICAL"));
        if (severe && account.isActive()) {
            account.freeze();
            recordTransition(account, AccountStatus.ACTIVE,
                    "ANOMALY (" + severity + "): " + description, CurrentUser.SYSTEM_ID);
        } else {
            log.warn("Anomaly on account {} (severity={}): {}", accountId, severity, description);
        }
    }

    // ----------------------------------------------------------------- helpers

    private BankAccount lock(Long accountId) {
        return accounts.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + accountId + " not found"));
    }

    private void checkCurrency(BankAccount account, String currency) {
        if (currency != null && !currency.equalsIgnoreCase(account.getCurrency())) {
            throw BusinessRuleException.conflict("Currency mismatch: account is in " + account.getCurrency());
        }
    }

    private void enforceDebitRules(BankAccount account, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) return; // aggregate validates the amount with the domain error
        BigDecimal minimum = account.getType() == AccountType.SAVINGS
                ? savingsMinimumBalance : BigDecimal.ZERO;
        BigDecimal availableAfter = account.getAvailableBalance().subtract(amount);
        if (availableAfter.compareTo(minimum) < 0) {
            throw BusinessRuleException.conflict("This operation would bring the account below its minimum available balance of "
                    + minimum + " " + account.getCurrency());
        }
        Instant startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant();
        BigDecimal completedToday = ledger.sumByAccountAndTypeSince(account.getId(), EntryType.DEBIT, startOfDay);
        BigDecimal reserved = reservations.sumByAccountAndStatus(account.getId(), ReservationStatus.RESERVED);
        BigDecimal projected = completedToday.add(reserved).add(amount);
        if (projected.compareTo(dailyDebitLimit) > 0) {
            throw BusinessRuleException.conflict("Daily account debit limit exceeded: " + projected + " / " + dailyDebitLimit
                    + " " + account.getCurrency());
        }
    }

    private void recordTransition(BankAccount account, AccountStatus old, String reason, Long actor) {
        history.save(AccountStatusHistory.of(account, old, account.getStatus(), reason, actor));
    }
}
