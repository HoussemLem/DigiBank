package tn.esprit.bankaccount.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.bankaccount.dto.AccountResponse;
import tn.esprit.bankaccount.dto.LedgerEntryResponse;
import tn.esprit.bankaccount.dto.MoneyOperationRequest;
import tn.esprit.bankaccount.dto.ReservationResponse;
import tn.esprit.bankaccount.dto.ReserveFundsRequest;
import tn.esprit.bankaccount.dto.StatusChangeRequest;
import tn.esprit.bankaccount.security.CurrentUser;
import tn.esprit.bankaccount.service.AccountOperationsService;

/**
 * Advanced business operations. Reserved to ADMIN, BANK_AGENT and internal service accounts (ROLE_SERVICE):
 * a client never moves money directly, the Transaction / Card &amp; Payment services do it for him.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Account operations", description = "Debit, credit, reservations, freeze")
public class AccountOperationsController {

    private final AccountOperationsService operations;
    private final CurrentUser currentUser;

    @PostMapping("/accounts/{id}/debit")
    @Operation(summary = "Debit the account (idempotent on reference)")
    public LedgerEntryResponse debit(@PathVariable Long id, @Valid @RequestBody MoneyOperationRequest request) {
        return operations.debit(id, request.amount(), request.reference(), request.currency());
    }

    @PostMapping("/accounts/{id}/credit")
    @Operation(summary = "Credit the account (idempotent on reference)")
    public LedgerEntryResponse credit(@PathVariable Long id, @Valid @RequestBody MoneyOperationRequest request) {
        return operations.credit(id, request.amount(), request.reference(), request.currency());
    }

    @PostMapping("/accounts/{id}/reserve")
    @Operation(summary = "Put funds on hold")
    public ReservationResponse reserve(@PathVariable Long id, @Valid @RequestBody ReserveFundsRequest request) {
        return operations.reserveFunds(id, request.amount(), request.reference(), request.currency(),
                request.ttlMinutes());
    }

    @PostMapping("/reservations/{reference}/capture")
    @Operation(summary = "Turn a reservation into a debit")
    public LedgerEntryResponse capture(@PathVariable String reference) {
        return operations.captureFunds(reference);
    }

    @PostMapping("/reservations/{reference}/release")
    @Operation(summary = "Release a reservation")
    public ReservationResponse release(@PathVariable String reference) {
        return operations.releaseFunds(reference);
    }

    @PostMapping("/accounts/{id}/freeze")
    @Operation(summary = "Freeze an ACTIVE account")
    public AccountResponse freeze(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request) {
        return operations.freeze(id, request.reason(), currentUser.actorId());
    }

    @PostMapping("/accounts/{id}/unfreeze")
    @Operation(summary = "Unfreeze a FROZEN account")
    public AccountResponse unfreeze(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request) {
        return operations.unfreeze(id, request.reason(), currentUser.actorId());
    }
}
