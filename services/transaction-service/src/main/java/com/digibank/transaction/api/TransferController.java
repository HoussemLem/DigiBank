package com.digibank.transaction.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.digibank.transaction.dto.*;
import com.digibank.transaction.domain.enums.TransferStatus;
import com.digibank.transaction.service.ITransferService;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransferController {

    private final ITransferService transferService;

    // ------------------------------------------------------------------ CRUD

    /** Create a transfer (status PENDING). */
    @PostMapping
    public ResponseEntity<TransferResponse> create(@Valid @RequestBody TransferRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.create(request, idempotencyKey));
    }

    /** List transfers, optional filters: ?clientId=  ?status=  ?accountId= */
    @GetMapping
    public List<TransferResponse> findAll(@RequestParam(required = false) String clientId,
                                          @RequestParam(required = false) TransferStatus status,
                                          @RequestParam(required = false) Long accountId) {
        return transferService.findAll(clientId, status, accountId);
    }

    @GetMapping("/{id}")
    public TransferResponse findById(@PathVariable Long id) {
        return transferService.findById(id);
    }

    @GetMapping("/reference/{reference}")
    public TransferResponse findByReference(@PathVariable String reference) {
        return transferService.findByReference(reference);
    }

    /** Update a transfer (only while PENDING). */
    @PutMapping("/{id}")
    public TransferResponse update(@PathVariable Long id, @Valid @RequestBody TransferRequest request) {
        return transferService.update(id, request);
    }

    /** Delete a transfer (forbidden once COMPLETED). */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        transferService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------ business actions

    /** Run the checks: PENDING -> VALIDATED or REJECTED. */
    @PostMapping("/{id}/validate")
    public TransferResponse validate(@PathVariable Long id) {
        return transferService.validate(id);
    }

    /** Move the money: VALIDATED -> COMPLETED (or FAILED). */
    @PostMapping("/{id}/execute")
    public TransferResponse execute(@PathVariable Long id) {
        return transferService.execute(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public TransferResponse approveHighValue(@PathVariable Long id, org.springframework.security.core.Authentication auth) {
        return transferService.approveHighValue(id, auth.getName());
    }

    /** Cancel: PENDING / VALIDATED -> CANCELLED. */
    @PostMapping("/{id}/cancel")
    public TransferResponse cancel(@PathVariable Long id, @RequestBody(required = false) CancelRequest body) {
        return transferService.cancel(id, body == null ? null : body.reason());
    }

    @GetMapping("/{id}/validations")
    public List<ValidationResponse> validations(@PathVariable Long id) {
        return transferService.getValidations(id);
    }

    @GetMapping("/{id}/history")
    public List<StatusHistoryResponse> history(@PathVariable Long id) {
        return transferService.getHistory(id);
    }
}
