package com.digibank.loancredit.api;

import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.dto.InstallmentResponse;
import com.digibank.loancredit.dto.LoanItemResponse;
import com.digibank.loancredit.dto.RegisterPaymentRequest;
import com.digibank.loancredit.service.LoanItemService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/loans/items")
public class LoanItemController {

    private final LoanItemService loanItemService;

    public LoanItemController(LoanItemService loanItemService) {
        this.loanItemService = loanItemService;
    }

    @GetMapping
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<Page<LoanItemResponse>> getAllLoanItems(
            @RequestParam(required = false) LoanStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(loanItemService.getAllLoanItems(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanItemResponse> getLoanItemById(@PathVariable Long id) {
        return ResponseEntity.ok(loanItemService.getLoanItemById(id));
    }

    @GetMapping("/contract/{contractNumber}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanItemResponse> getLoanItemByContractNumber(@PathVariable String contractNumber) {
        return ResponseEntity.ok(loanItemService.getLoanItemByContractNumber(contractNumber));
    }

    @GetMapping("/account/{accountId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<LoanItemResponse>> getLoanItemsByAccount(
            @PathVariable Long accountId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(loanItemService.getLoanItemsByAccount(accountId, pageable));
    }

    @GetMapping("/{id}/installments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<InstallmentResponse>> getInstallments(@PathVariable Long id) {
        return ResponseEntity.ok(loanItemService.getInstallments(id));
    }

    @PostMapping("/{id}/disburse")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanItemResponse> disburse(@PathVariable Long id) {
        return ResponseEntity.ok(loanItemService.disburse(id));
    }

    @PostMapping("/{id}/cancel-disbursement")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanItemResponse> cancelDisbursement(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = (body != null) ? body.get("reason") : "Disbursement cancelled by agent/saga";
        return ResponseEntity.ok(loanItemService.cancelDisbursement(id, reason));
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanItemResponse> registerPayment(
            @PathVariable Long id,
            @Valid @RequestBody RegisterPaymentRequest request) {
        return ResponseEntity.ok(loanItemService.registerPayment(id, request));
    }
}
