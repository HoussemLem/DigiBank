package com.digibank.notification.service;

import com.digibank.notification.domain.enums.AlertSeverity;
import com.digibank.notification.domain.enums.AlertStatus;
import com.digibank.notification.domain.model.BankingAlert;
import com.digibank.notification.dto.AlertResolutionRequest;
import com.digibank.notification.dto.BankingAlertResponse;
import com.digibank.notification.dto.CreateBankingAlertRequest;
import com.digibank.notification.dto.UpdateBankingAlertRequest;
import com.digibank.notification.exception.ResourceNotFoundException;
import com.digibank.notification.repository.BankingAlertRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.List;

@Service @Transactional
public class BankingAlertService {
    private final BankingAlertRepository repository;
    public BankingAlertService(BankingAlertRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public Page<BankingAlertResponse> list(AlertStatus status, AlertSeverity severity, int page, int size) {
        PageRequest req = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<BankingAlert> result;
        if (status != null && severity != null) result = repository.findByStatusAndSeverityOrderByCreatedAtDesc(status, severity, req);
        else if (status != null) result = repository.findByStatusOrderByCreatedAtDesc(status, req);
        else if (severity != null) result = repository.findBySeverityOrderByCreatedAtDesc(severity, req);
        else result = repository.findAllByOrderByCreatedAtDesc(req);
        return result.map(BankingAlertResponse::new);
    }
    @Transactional(readOnly = true) public BankingAlertResponse get(UUID id) { return new BankingAlertResponse(find(id)); }

    public BankingAlertResponse createManual(CreateBankingAlertRequest request, String createdBy) {
        BankingAlert alert = new BankingAlert(null, "staff:" + createdBy, request.category().trim(), request.title().trim(),
                request.description().trim(), request.severity(), request.accountId(), request.clientUserId());
        return new BankingAlertResponse(repository.save(alert));
    }

    public BankingAlertResponse update(UUID id, UpdateBankingAlertRequest request) {
        BankingAlert alert = find(id);
        alert.updateDetails(request.category(), request.title(), request.description(), request.severity(), request.accountId(), request.clientUserId());
        return new BankingAlertResponse(repository.save(alert));
    }

    public void delete(UUID id) { repository.delete(find(id)); }

    public BankingAlertResponse recordSignal(String eventId, String source, String category, String title,
                                               String description, AlertSeverity severity, Long accountId, UUID clientUserId) {
        String normalizedEventId = clean(eventId);
        if (normalizedEventId != null) {
            var existing = repository.findBySourceEventId(normalizedEventId);
            if (existing.isPresent()) return new BankingAlertResponse(existing.get());
        }
        BankingAlert alert = new BankingAlert(normalizedEventId, cleanOr(source, "banking-risk"),
                cleanOr(category, "RISK_SIGNAL"), cleanOr(title, "Banking risk signal"),
                cleanOr(description, "A banking risk signal requires staff review."),
                severity != null ? severity : AlertSeverity.MEDIUM, accountId, clientUserId);
        return new BankingAlertResponse(repository.save(alert));
    }
    public BankingAlertResponse acknowledge(UUID id, UUID agentId) { BankingAlert a = find(id); a.acknowledge(agentId); return new BankingAlertResponse(repository.save(a)); }
    public BankingAlertResponse resolve(UUID id, UUID agentId, AlertResolutionRequest req) { BankingAlert a = find(id); a.resolve(agentId, req.note()); return new BankingAlertResponse(repository.save(a)); }
    public BankingAlertResponse reopen(UUID id) { BankingAlert a = find(id); a.reopen(); return new BankingAlertResponse(repository.save(a)); }

    /** Escalates unattended cases once, keeping the case in the same staff workflow. */
    public int escalateOverdueCases(int openSlaMinutes, int acknowledgedSlaMinutes) {
        LocalDateTime now = LocalDateTime.now();
        var overdue = repository.findByStatusInAndCreatedAtBefore(
                List.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED), now.minusMinutes(Math.max(1, openSlaMinutes)));
        int escalated = 0;
        for (BankingAlert alert : overdue) {
            boolean slaElapsed = alert.getStatus() == AlertStatus.OPEN
                    ? alert.getCreatedAt().isBefore(now.minusMinutes(Math.max(1, openSlaMinutes)))
                    : alert.getAcknowledgedAt() != null && alert.getAcknowledgedAt().isBefore(now.minusMinutes(Math.max(1, acknowledgedSlaMinutes)));
            if (slaElapsed && alert.getEscalatedAt() == null) {
                alert.escalate();
                escalated++;
            }
        }
        if (escalated > 0) repository.saveAll(overdue);
        return escalated;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> statistics() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AlertStatus s : AlertStatus.values()) byStatus.put(s.name(), repository.countByStatus(s));
        Map<String, Long> bySeverity = new LinkedHashMap<>();
        for (AlertSeverity s : AlertSeverity.values()) bySeverity.put(s.name(), repository.countBySeverity(s));
        return Map.of("total", repository.count(), "byStatus", byStatus, "bySeverity", bySeverity);
    }
    private BankingAlert find(UUID id) { return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + id)); }
    private static String clean(String v) { return v == null || v.isBlank() ? null : v.trim(); }
    private static String cleanOr(String v, String d) { String c = clean(v); return c == null ? d : c; }
}
