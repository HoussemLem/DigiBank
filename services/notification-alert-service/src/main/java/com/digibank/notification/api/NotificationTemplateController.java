package com.digibank.notification.api;

import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.RenderedMessage;
import com.digibank.notification.dto.CreateTemplateRequest;
import com.digibank.notification.dto.NotificationTemplateResponse;
import com.digibank.notification.dto.UpdateTemplateRequest;
import com.digibank.notification.service.TemplateService;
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
@RequestMapping("/api/notifications/templates")
public class NotificationTemplateController {

    private final TemplateService templateService;

    public NotificationTemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<Page<NotificationTemplateResponse>> getTemplates(
            @RequestParam(required = false) NotificationType type,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(templateService.getTemplates(type, active, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationTemplateResponse> getTemplate(@PathVariable UUID id) {
        return ResponseEntity.ok(templateService.getTemplateById(id));
    }

    @GetMapping("/code/{code}")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<List<NotificationTemplateResponse>> getTemplatesByCode(@PathVariable String code) {
        return ResponseEntity.ok(templateService.getTemplatesByCode(code));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationTemplateResponse> createTemplate(@Valid @RequestBody CreateTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templateService.createTemplate(request));
    }

    /** Changing subject or body increments the template version. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationTemplateResponse> updateTemplate(@PathVariable UUID id,
                                                                       @Valid @RequestBody UpdateTemplateRequest request) {
        return ResponseEntity.ok(templateService.updateTemplate(id, request));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationTemplateResponse> activateTemplate(@PathVariable UUID id) {
        return ResponseEntity.ok(templateService.activateTemplate(id));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<NotificationTemplateResponse> deactivateTemplate(@PathVariable UUID id) {
        return ResponseEntity.ok(templateService.deactivateTemplate(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<Void> deleteTemplate(@PathVariable UUID id) {
        templateService.deleteTemplate(id);
        return ResponseEntity.noContent().build();
    }

    /** Renders the template with the given variables without sending anything. */
    @PostMapping("/{id}/preview")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<RenderedMessage> previewTemplate(@PathVariable UUID id,
                                                           @RequestBody(required = false) Map<String, Object> variables) {
        return ResponseEntity.ok(templateService.preview(id, variables != null ? variables : Map.of()));
    }
}
