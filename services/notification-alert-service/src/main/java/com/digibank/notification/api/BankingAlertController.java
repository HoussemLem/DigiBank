package com.digibank.notification.api;

import com.digibank.notification.domain.enums.AlertSeverity;
import com.digibank.notification.domain.enums.AlertStatus;
import com.digibank.notification.dto.AlertResolutionRequest;
import com.digibank.notification.dto.BankingAlertResponse;
import com.digibank.notification.dto.CreateBankingAlertRequest;
import com.digibank.notification.dto.UpdateBankingAlertRequest;
import com.digibank.notification.service.BankingAlertService;
import com.digibank.notification.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController @RequestMapping("/api/alerts")
@PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
public class BankingAlertController {
    private final BankingAlertService service;
    public BankingAlertController(BankingAlertService service) { this.service = service; }
    @GetMapping public Page<BankingAlertResponse> list(@RequestParam(required = false) AlertStatus status,
            @RequestParam(required = false) AlertSeverity severity, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) { return service.list(status, severity, page, size); }
    @GetMapping("/stats") public Map<String, Object> stats() { return service.statistics(); }
    @GetMapping("/{id}") public BankingAlertResponse get(@PathVariable UUID id) { return service.get(id); }
    @PostMapping public BankingAlertResponse create(@Valid @RequestBody CreateBankingAlertRequest request) {
        return service.createManual(request, SecurityUtils.getCurrentUsername());
    }
    @PutMapping("/{id}") public BankingAlertResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateBankingAlertRequest request) {
        return service.update(id, request);
    }
    @DeleteMapping("/{id}") public void delete(@PathVariable UUID id) { service.delete(id); }
    @PatchMapping("/{id}/acknowledge") public BankingAlertResponse acknowledge(@PathVariable UUID id) { return service.acknowledge(id, SecurityUtils.getCurrentUserId()); }
    @PatchMapping("/{id}/resolve") public BankingAlertResponse resolve(@PathVariable UUID id, @Valid @RequestBody AlertResolutionRequest req) { return service.resolve(id, SecurityUtils.getCurrentUserId(), req); }
    @PatchMapping("/{id}/reopen") public BankingAlertResponse reopen(@PathVariable UUID id) { return service.reopen(id); }
}
