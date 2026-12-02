package com.digibank.loancredit.api;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.dto.*;
import com.digibank.loancredit.service.LoanApplicationService;
import com.digibank.loancredit.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/loans/applications")
public class LoanApplicationController {

    private final LoanApplicationService applicationService;

    public LoanApplicationController(LoanApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanApplicationResponse> submitApplication(@Valid @RequestBody SubmitLoanApplicationRequest request) {
        Long applicantId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();
        LoanApplicationResponse response = applicationService.submitApplication(request, applicantId, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/reapply")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanApplicationResponse> reapplyApplication(@Valid @RequestBody ReapplyLoanApplicationRequest request) {
        Long applicantId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();
        LoanApplicationResponse response = applicationService.reapplyApplication(request, applicantId, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<LoanApplicationResponse>> getMyApplications(@PageableDefault(size = 20) Pageable pageable) {
        Long applicantId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(applicationService.getMyApplications(applicantId, pageable));
    }

    @GetMapping
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<Page<LoanApplicationResponse>> getAllApplications(
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(applicationService.getAllApplications(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanApplicationResponse> getApplicationById(@PathVariable Long id) {
        return ResponseEntity.ok(applicationService.getApplicationById(id));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<LoanApplicationHistoryResponse>> getApplicationHistory(@PathVariable Long id) {
        return ResponseEntity.ok(applicationService.getApplicationHistory(id));
    }

    @GetMapping("/{id}/decision")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanDecisionResponse> getApplicationDecision(@PathVariable Long id) {
        return ResponseEntity.ok(applicationService.getApplicationDecision(id));
    }

    @PatchMapping("/{id}/review")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanApplicationResponse> startReview(@PathVariable Long id) {
        Long agentId = SecurityUtils.getCurrentUserId();
        String agentUsername = SecurityUtils.getCurrentUsername();
        return ResponseEntity.ok(applicationService.startReview(id, agentId, agentUsername));
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanDecisionResponse> decideApplication(
            @PathVariable Long id,
            @Valid @RequestBody LoanDecisionRequest request) {
        Long agentId = SecurityUtils.getCurrentUserId();
        String agentUsername = SecurityUtils.getCurrentUsername();
        return ResponseEntity.ok(applicationService.decideApplication(id, agentId, agentUsername, request));
    }

    @PatchMapping("/{id}/withdraw")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoanApplicationResponse> withdrawApplication(@PathVariable Long id) {
        Long applicantId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();
        return ResponseEntity.ok(applicationService.withdrawApplication(id, applicantId, username));
    }
}
