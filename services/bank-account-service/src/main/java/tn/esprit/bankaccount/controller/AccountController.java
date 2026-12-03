package tn.esprit.bankaccount.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.bankaccount.dto.AccountResponse;
import tn.esprit.bankaccount.dto.AccountValidationResponse;
import tn.esprit.bankaccount.dto.BalanceResponse;
import tn.esprit.bankaccount.dto.FundsCheckResponse;
import tn.esprit.bankaccount.dto.LedgerEntryResponse;
import tn.esprit.bankaccount.dto.OpenAccountRequest;
import tn.esprit.bankaccount.dto.ReservationResponse;
import tn.esprit.bankaccount.dto.StatusHistoryResponse;
import tn.esprit.bankaccount.dto.UpdateAccountRequest;
import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.security.CurrentUser;
import tn.esprit.bankaccount.service.AccountOperationsService;
import tn.esprit.bankaccount.service.AccountService;

/** CRUD + read-only queries. Ownership is enforced in the service (CLIENT sees only his own accounts). */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "CRUD and queries")
public class AccountController {

    private static final String STAFF = "hasAnyRole('ADMIN','ADMINISTRATOR','BANK_AGENT','SERVICE')";

    private final AccountService accountService;
    private final AccountOperationsService operations;
    private final CurrentUser currentUser;

    // ------------------------------------------------------------------ CRUD

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open an account")
    public AccountResponse open(@Valid @RequestBody OpenAccountRequest request) {
        return accountService.open(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an account by id")
    public AccountResponse get(@PathVariable Long id) {
        return accountService.get(id);
    }

    @GetMapping("/number/{accountNumber}")
    @Operation(summary = "Get an account by account number")
    public AccountResponse getByNumber(@PathVariable String accountNumber) {
        return accountService.getByNumber(accountNumber);
    }

    @GetMapping("/me")
    @Operation(summary = "Accounts of the authenticated user")
    public List<AccountResponse> mine() {
        return accountService.mine();
    }

    @GetMapping
    @Operation(summary = "Search accounts (filters: ownerId, status, type)")
    public Page<AccountResponse> search(@RequestParam(required = false) Long ownerId,
                                        @RequestParam(required = false) AccountStatus status,
                                        @RequestParam(required = false) AccountType type,
                                        @ParameterObject Pageable pageable) {
        return accountService.search(ownerId, status, type, pageable);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an account (type, only while ACTIVE)")
    public AccountResponse update(@PathVariable Long id, @Valid @RequestBody UpdateAccountRequest request) {
        return accountService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Close an account (soft delete, needs a zero balance)")
    public AccountResponse close(@PathVariable Long id,
                                 @RequestParam(defaultValue = "Closed by staff") String reason) {
        return operations.close(id, reason, currentUser.actorId());
    }

    // --------------------------------------------------------------- queries

    @GetMapping("/{id}/balance")
    @Operation(summary = "Balance, reserved amount and available balance")
    public BalanceResponse balance(@PathVariable Long id) {
        return accountService.balance(id);
    }

    @GetMapping("/{id}/check-funds")
    @Operation(summary = "Is the available balance enough? (pre-check used by Transaction)")
    public FundsCheckResponse checkFunds(@PathVariable Long id, @RequestParam BigDecimal amount) {
        return accountService.checkFunds(id, amount);
    }

    @GetMapping("/{id}/validate")
    @Operation(summary = "Is the account valid and active? (check used by Card & Payment)")
    public AccountValidationResponse validate(@PathVariable Long id) {
        return accountService.validate(id);
    }

    @GetMapping("/{id}/ledger")
    @Operation(summary = "Account statement, optionally between two instants (ISO-8601)")
    public Page<LedgerEntryResponse> ledger(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @ParameterObject Pageable pageable) {
        return accountService.ledger(id, from, to, pageable);
    }

    @GetMapping("/{id}/reservations")
    @Operation(summary = "Funds reservations of the account")
    public Page<ReservationResponse> reservations(@PathVariable Long id, @ParameterObject Pageable pageable) {
        return accountService.reservations(id, pageable);
    }

    @GetMapping("/{id}/status-history")
    @Operation(summary = "Audit trail of status changes")
    public List<StatusHistoryResponse> statusHistory(@PathVariable Long id) {
        return accountService.statusHistory(id);
    }
}
