package com.digibank.notification.api;

import com.digibank.notification.dto.NotificationDeliveryResponse;
import com.digibank.notification.service.NotificationOrchestrator;
import com.digibank.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications/admin")
@PreAuthorize("hasRole('ADMINISTRATOR')")
public class NotificationAdminController {

    private final NotificationOrchestrator orchestrator;
    private final NotificationService notificationService;

    public NotificationAdminController(NotificationOrchestrator orchestrator, NotificationService notificationService) {
        this.orchestrator = orchestrator;
        this.notificationService = notificationService;
    }

    /** Runs the retry scheduler now instead of waiting for its next tick. */
    @PostMapping("/retry-deliveries")
    public ResponseEntity<Map<String, Object>> retryDueDeliveries() {
        int processed = orchestrator.retryDueDeliveries();
        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "Due deliveries processed.",
                "processedCount", processed,
                "timestamp", LocalDateTime.now()
        ));
    }

    /** Gives a FAILED delivery one more attempt, immediately. */
    @PostMapping("/deliveries/{id}/requeue")
    public ResponseEntity<NotificationDeliveryResponse> requeueDelivery(@PathVariable UUID id) {
        return ResponseEntity.ok(orchestrator.requeueDelivery(id));
    }

    /** Delivery receipt from a provider: marks a SENT delivery as DELIVERED. */
    @PostMapping("/deliveries/{id}/delivered")
    public ResponseEntity<NotificationDeliveryResponse> confirmDelivery(@PathVariable UUID id) {
        return ResponseEntity.ok(orchestrator.confirmDelivery(id));
    }

    @GetMapping("/deliveries/{id}")
    public ResponseEntity<NotificationDeliveryResponse> getDelivery(@PathVariable UUID id) {
        return ResponseEntity.ok(orchestrator.getDelivery(id));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        return ResponseEntity.ok(notificationService.getStatistics());
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAdminStatus() {
        return ResponseEntity.ok(Map.of(
                "service", "notification-alert-service",
                "status", "OPERATIONAL",
                "timestamp", LocalDateTime.now()
        ));
    }
}
