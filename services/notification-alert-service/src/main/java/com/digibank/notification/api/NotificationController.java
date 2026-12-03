package com.digibank.notification.api;

import com.digibank.notification.domain.enums.NotificationStatus;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.dto.CreateNotificationRequest;
import com.digibank.notification.dto.NotificationDeliveryResponse;
import com.digibank.notification.dto.NotificationResponse;
import com.digibank.notification.dto.UpdateNotificationRequest;
import com.digibank.notification.service.NotificationOrchestrator;
import com.digibank.notification.service.NotificationService;
import com.digibank.notification.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationOrchestrator orchestrator;

    public NotificationController(NotificationService notificationService, NotificationOrchestrator orchestrator) {
        this.notificationService = notificationService;
        this.orchestrator = orchestrator;
    }

    /** Manual notification sent by an agent or an administrator (other services use Kafka). */
    @PostMapping
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationResponse> createNotification(@Valid @RequestBody CreateNotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orchestrator.createAndDispatch(request));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<NotificationResponse>> getMyNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(required = false) NotificationType type,
            @PageableDefault(size = 20) Pageable pageable) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(notificationService.getMyNotifications(userId, unreadOnly, type, pageable));
    }

    @GetMapping("/my/unread-count")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Long>> getMyUnreadCount() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.countUnread(userId)));
    }

    @PatchMapping("/my/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Integer>> markAllAsRead() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(Map.of("updatedCount", notificationService.markAllAsRead(userId)));
    }

    @GetMapping
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<Page<NotificationResponse>> getAllNotifications(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) NotificationStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationService.getAllNotifications(userId, status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> getNotification(@PathVariable UUID id) {
        return ResponseEntity.ok(notificationService.getNotification(id, SecurityUtils.getCurrentUserId(),
                SecurityUtils.isBankAgent()));
    }

    @GetMapping("/{id}/deliveries")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<NotificationDeliveryResponse>> getDeliveries(@PathVariable UUID id) {
        return ResponseEntity.ok(notificationService.getDeliveries(id, SecurityUtils.getCurrentUserId(),
                SecurityUtils.isBankAgent()));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable UUID id) {
        return ResponseEntity.ok(notificationService.markAsRead(id, SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/{id}/unread")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> markAsUnread(@PathVariable UUID id) {
        return ResponseEntity.ok(notificationService.markAsUnread(id, SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationResponse> updateNotification(@PathVariable UUID id,
                                                                   @Valid @RequestBody UpdateNotificationRequest request) {
        return ResponseEntity.ok(notificationService.updateNotification(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteNotification(@PathVariable UUID id) {
        notificationService.deleteNotification(id, SecurityUtils.getCurrentUserId(), SecurityUtils.isAdministrator());
        return ResponseEntity.noContent().build();
    }
}
