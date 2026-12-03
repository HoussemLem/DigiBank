package com.digibank.notification.api;

import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.dto.NotificationResponse;
import com.digibank.notification.exception.GlobalExceptionHandler;
import com.digibank.notification.exception.UnauthorizedOperationException;
import com.digibank.notification.service.NotificationOrchestrator;
import com.digibank.notification.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NotificationControllerTest {

    private final UUID userId = UUID.randomUUID();
    private MockMvc mockMvc;
    private NotificationService notificationService;
    private NotificationOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        orchestrator = mock(NotificationOrchestrator.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new NotificationController(notificationService, orchestrator))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .subject(userId.toString()).claim("preferred_username", "agent1").build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_BANK_AGENT"))));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/notifications/my/unread-count uses the Keycloak sub as user id")
    void unreadCount() throws Exception {
        when(notificationService.countUnread(userId)).thenReturn(3L);

        mockMvc.perform(get("/api/notifications/my/unread-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(3));
    }

    @Test
    @DisplayName("POST /api/notifications returns 201 Created")
    void createNotification() throws Exception {
        Notification n = new Notification(userId, "Bienvenue", "Votre compte est ouvert.", NotificationType.ACCOUNT,
                NotificationPriority.LOW, null, null, "manual:1", null);
        when(orchestrator.createAndDispatch(any())).thenReturn(new NotificationResponse(n));

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","type":"ACCOUNT","priority":"LOW",
                                 "title":"Bienvenue","message":"Votre compte est ouvert.","email":"client1@digibank.com"}
                                """.formatted(userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Bienvenue"))
                .andExpect(jsonPath("$.read").value(false));
    }

    @Test
    @DisplayName("POST /api/notifications with invalid fields returns 400 VALIDATION_FAILED")
    void createNotificationValidation() throws Exception {
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"ACCOUNT\",\"email\":\"not-an-email\",\"phoneNumber\":\"12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.validationErrors.userId").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.phoneNumber").exists());
        verifyNoInteractions(orchestrator);
    }

    @Test
    @DisplayName("A malformed id returns 400, not 500")
    void malformedId() throws Exception {
        mockMvc.perform(get("/api/notifications/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Marking someone else's notification as read returns 403")
    void markAsReadForbidden() throws Exception {
        UUID id = UUID.randomUUID();
        when(notificationService.markAsRead(eq(id), eq(userId)))
                .thenThrow(new UnauthorizedOperationException("Only the recipient can change the read state."));

        mockMvc.perform(patch("/api/notifications/{id}/read", id))
                .andExpect(status().isForbidden());
    }
}
