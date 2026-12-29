package com.digibank.aiassistant.api;

import com.digibank.aiassistant.service.AssistantAnalyticsService;
import com.digibank.aiassistant.service.AssistantChatService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantAnalyticsService analyticsService;
    private final AssistantChatService chatService;

    public AssistantController(AssistantAnalyticsService analyticsService, AssistantChatService chatService) {
        this.analyticsService = analyticsService;
        this.chatService = chatService;
    }

    @PostMapping("/insights")
    @PreAuthorize("hasRole('CLIENT')")
    public AssistantInsightResponse insights(@Valid @RequestBody AssistantSnapshotRequest snapshot) {
        return analyticsService.analyze(snapshot);
    }

    @PostMapping("/chat")
    @PreAuthorize("hasRole('CLIENT')")
    public AssistantChatResponse chat(@Valid @RequestBody AssistantChatRequest request) {
        return new AssistantChatResponse(chatService.reply(request));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleChatServiceError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("message", exception.getReason() == null ? "Gemini could not answer." : exception.getReason()));
    }
}
