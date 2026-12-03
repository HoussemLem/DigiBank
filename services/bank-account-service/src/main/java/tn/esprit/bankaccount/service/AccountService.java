package tn.esprit.bankaccount.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.bankaccount.dto.AccountResponse;
import tn.esprit.bankaccount.dto.AccountValidationResponse;
import tn.esprit.bankaccount.dto.BalanceResponse;
import tn.esprit.bankaccount.dto.FundsCheckResponse;
import tn.esprit.bankaccount.dto.LedgerEntryResponse;
import tn.esprit.bankaccount.dto.OpenAccountRequest;
import tn.esprit.bankaccount.dto.ReservationResponse;
import tn.esprit.bankaccount.dto.StatusHistoryResponse;
import tn.esprit.bankaccount.dto.UpdateAccountRequest;
import tn.esprit.bankaccount.entity.AccountStatusHistory;
import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.enums.EntryType;
import tn.esprit.bankaccount.event.AccountOpenedEvent;
import tn.esprit.bankaccount.exception.BusinessRuleException;
import tn.esprit.bankaccount.exception.ResourceNotFoundException;
import tn.esprit.bankaccount.repository.AccountStatusHistoryRepository;
import tn.esprit.bankaccount.repository.BankAccountRepository;
import tn.esprit.bankaccount.repository.FundsReservationRepository;
import tn.esprit.bankaccount.repository.LedgerEntryRepository;
import tn.esprit.bankaccount.security.CurrentUser;

/** CRUD side of the service: open, read, search, update + all read-only queries. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class AccountService {

    private final BankAccountRepository accounts;
    private final LedgerEntryRepository ledger;
    private final FundsReservationRepository reservations;
    private final AccountStatusHistoryRepository history;
    private final AccountNumberGenerator numberGenerator;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;

    // ------------------------------------------------------------------ CREATE

    @Transactional
    public AccountResponse open(OpenAccountRequest request) {
        Long ownerId = resolveOwnerId(request.ownerId());
        BigDecimal deposit = request.initialDeposit() == null ? BigDecimal.ZERO : request.initialDeposit();
        BankAccount account = openInternal(ownerId, request.type(), request.currency().toUpperCase(),
                deposit, currentUser.actorId());
        return AccountResponse.from(account);
    }

    /** Used by the KycVerified listener: one default CURRENT account per verified user, idempotent. */
    @Transactional
    public void openDefaultAccountIfAbsent(Long userId, String currency) {
        if (accounts.existsByOwnerId(userId)) {
            log.info("User {} already has an account, KycVerified ignored", userId);
            return;
        }
        openInternal(userId, AccountType.CURRENT, currency, BigDecimal.ZERO, CurrentUser.SYSTEM_ID);
    }

    private BankAccount openInternal(Long ownerId, AccountType type, String currency,
                                     BigDecimal initialDeposit, Long actor) {
        String number;
        do {
            number = numberGenerator.next();
        } while (accounts.existsByAccountNumber(number));

        BankAccount account = accounts.save(BankAccount.create(number, ownerId, type, currency));
        history.save(AccountStatusHistory.of(account, null, AccountStatus.ACTIVE, "ACCOUNT_OPENED", actor));

        if (initialDeposit.signum() > 0) {
            account.credit(initialDeposit);
            ledger.save(LedgerEntry.of(account, "OPEN-" + number, EntryType.CREDIT, initialDeposit));
        }
        events.publishEvent(new AccountOpenedEvent(account.getId(), account.getAccountNumber(),
                account.getOwnerId(), account.getType(), account.getCurrency(), account.getOpenedAt()));
        return account;
    }

    private Long resolveOwnerId(Long requested) {
        if (requested != null) {
            return requested;
        }
        if (currentUser.isStaff()) {
            return 1L;
        }
        Long me = currentUser.userId();
        return me != null ? me : 1L;
    }

    // -------------------------------------------------------------------- READ

    public AccountResponse get(Long id) {
        return AccountResponse.from(loadAuthorized(id));
    }

    public AccountResponse getByNumber(String accountNumber) {
        BankAccount account = accounts.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + accountNumber + " not found"));
        currentUser.assertCanAccess(account);
        return AccountResponse.from(account);
    }

    public List<AccountResponse> mine() {
        return accounts.findByOwnerId(currentUser.userId()).stream().map(AccountResponse::from).toList();
    }

    public Page<AccountResponse> search(Long ownerId, AccountStatus status, AccountType type, Pageable pageable) {
        Long effectiveOwner = ownerId;
        if (!currentUser.isStaff()) {
            Long me = currentUser.userId();
            if (ownerId != null && !ownerId.equals(me)) {
                throw new AccessDeniedException("You can only list your own accounts");
            }
            effectiveOwner = me;
        }
        final Long owner = effectiveOwner;
        Specification<BankAccount> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (owner != null) {
                predicates.add(cb.equal(root.get("ownerId"), owner));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return accounts.findAll(spec, pageable).map(AccountResponse::from);
    }

    public BalanceResponse balance(Long id) {
        return BalanceResponse.from(loadAuthorized(id));
    }

    /** Pre-check used by the Transaction service before a transfer. */
    public FundsCheckResponse checkFunds(Long id, BigDecimal amount) {
        BankAccount a = loadAuthorized(id);
        boolean sufficient = a.isActive() && a.getAvailableBalance().compareTo(amount) >= 0;
        return new FundsCheckResponse(a.getId(), a.getCurrency(), amount, a.getAvailableBalance(),
                a.isActive(), sufficient);
    }

    /** Check used by Card &amp; Payment: does the account exist and is it active? */
    public AccountValidationResponse validate(Long id) {
        return AccountValidationResponse.from(loadAuthorized(id));
    }

    public Page<LedgerEntryResponse> ledger(Long id, Instant from, Instant to, Pageable pageable) {
        loadAuthorized(id);
        Instant start = from != null ? from : Instant.EPOCH;
        Instant end = to != null ? to : Instant.now().plus(1, ChronoUnit.DAYS);
        return ledger.findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(id, start, end, pageable)
                .map(LedgerEntryResponse::from);
    }

    public Page<ReservationResponse> reservations(Long id, Pageable pageable) {
        loadAuthorized(id);
        return reservations.findByAccountId(id, pageable).map(ReservationResponse::from);
    }

    public List<StatusHistoryResponse> statusHistory(Long id) {
        loadAuthorized(id);
        return history.findByAccountIdOrderByChangedAtDescIdDesc(id).stream()
                .map(StatusHistoryResponse::from).toList();
    }

    // ------------------------------------------------------------------ UPDATE

    @Transactional
    public AccountResponse update(Long id, UpdateAccountRequest request) {
        BankAccount account = loadAuthorized(id);
        account.changeType(request.type());
        return AccountResponse.from(account);
    }

    // ----------------------------------------------------------------- helpers

    private BankAccount loadAuthorized(Long id) {
        BankAccount account = accounts.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + id + " not found"));
        currentUser.assertCanAccess(account);
        return account;
    }
}
