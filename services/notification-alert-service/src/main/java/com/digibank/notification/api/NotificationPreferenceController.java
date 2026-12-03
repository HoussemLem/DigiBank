package com.digibank.notification.api;

import com.digibank.notification.dto.EffectivePreferenceResponse;
import com.digibank.notification.dto.NotificationPreferenceResponse;
import com.digibank.notification.dto.PreferenceRequest;
import com.digibank.notification.dto.UpdatePreferenceRequest;
import com.digibank.notification.service.PreferenceService;
import com.digibank.notification.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications/preferences")
@PreAuthorize("isAuthenticated()")
public class NotificationPreferenceController {

    private final PreferenceService preferenceService;

    public NotificationPreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    /** Saved preferences of the current user. */
    @GetMapping
    public ResponseEntity<List<NotificationPreferenceResponse>> getMyPreferences() {
        return ResponseEntity.ok(preferenceService.getUserPreferences(SecurityUtils.getCurrentUserId()));
    }

    /** Full type x channel matrix with defaults applied, for the settings screen. */
    @GetMapping("/effective")
    public ResponseEntity<List<EffectivePreferenceResponse>> getMyEffectivePreferences() {
        return ResponseEntity.ok(preferenceService.getEffectivePreferences(SecurityUtils.getCurrentUserId()));
    }

    /** Creates the preference (201) or updates it if this type + channel already has one (200). */
    @PostMapping
    public ResponseEntity<NotificationPreferenceResponse> savePreference(@Valid @RequestBody PreferenceRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        boolean existed = preferenceService.exists(userId, request.getNotificationType(), request.getChannel());
        NotificationPreferenceResponse saved = preferenceService.savePreference(userId, request);
        return ResponseEntity.status(existed ? HttpStatus.OK : HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationPreferenceResponse> getPreference(@PathVariable UUID id) {
        return ResponseEntity.ok(preferenceService.getPreference(id, SecurityUtils.getCurrentUserId(),
                SecurityUtils.isAdministrator()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<NotificationPreferenceResponse> updatePreference(@PathVariable UUID id,
                                                                           @Valid @RequestBody UpdatePreferenceRequest request) {
        return ResponseEntity.ok(preferenceService.updatePreference(id, SecurityUtils.getCurrentUserId(),
                SecurityUtils.isAdministrator(), request.getEnabled()));
    }

    @PatchMapping("/{id}/enable")
    public ResponseEntity<NotificationPreferenceResponse> enablePreference(@PathVariable UUID id) {
        return ResponseEntity.ok(preferenceService.enablePreference(id, SecurityUtils.getCurrentUserId(),
                SecurityUtils.isAdministrator()));
    }

    @PatchMapping("/{id}/disable")
    public ResponseEntity<NotificationPreferenceResponse> disablePreference(@PathVariable UUID id) {
        return ResponseEntity.ok(preferenceService.disablePreference(id, SecurityUtils.getCurrentUserId(),
                SecurityUtils.isAdministrator()));
    }

    /** Removes the preference: the channel goes back to its default behaviour. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePreference(@PathVariable UUID id) {
        preferenceService.deletePreference(id, SecurityUtils.getCurrentUserId(), SecurityUtils.isAdministrator());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<List<EffectivePreferenceResponse>> getUserEffectivePreferences(@PathVariable UUID userId) {
        return ResponseEntity.ok(preferenceService.getEffectivePreferences(userId));
    }
}
