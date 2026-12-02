package com.digibank.loancredit.api;

import com.digibank.loancredit.service.LoanSchedulerService;
import com.digibank.loancredit.service.OutboxPublisherService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/loans/admin")
@PreAuthorize("hasRole('ADMINISTRATOR')")
public class LoanAdminController {

    private final LoanSchedulerService schedulerService;
    private final OutboxPublisherService outboxPublisherService;

    public LoanAdminController(LoanSchedulerService schedulerService, OutboxPublisherService outboxPublisherService) {
        this.schedulerService = schedulerService;
        this.outboxPublisherService = outboxPublisherService;
    }

    @PostMapping("/detect-late-installments")
    public ResponseEntity<Map<String, Object>> detectLateInstallments() {
        int updatedCount = schedulerService.detectLateInstallments();
        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "Late installments detection executed successfully.",
                "updatedCount", updatedCount,
                "timestamp", LocalDateTime.now()
        ));
    }

    @PostMapping("/retry-outbox")
    public ResponseEntity<Map<String, Object>> retryOutbox() {
        int resetCount = outboxPublisherService.retryFailedEvents();
        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "Failed outbox events reset to PENDING for retry.",
                "resetCount", resetCount,
                "timestamp", LocalDateTime.now()
        ));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAdminStatus() {
        return ResponseEntity.ok(Map.of(
                "service", "loan-credit-service",
                "status", "OPERATIONAL",
                "timestamp", LocalDateTime.now()
        ));
    }
}
