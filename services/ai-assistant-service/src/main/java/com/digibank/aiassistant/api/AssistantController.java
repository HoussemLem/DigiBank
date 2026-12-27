package com.digibank.aiassistant.api;

import com.digibank.aiassistant.service.AssistantAnalyticsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantAnalyticsService analyticsService;

    public AssistantController(AssistantAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @PostMapping("/insights")
    @PreAuthorize("hasRole('CLIENT')")
    public AssistantInsightResponse insights(@Valid @RequestBody AssistantSnapshotRequest snapshot) {
        return analyticsService.analyze(snapshot);
    }
}
