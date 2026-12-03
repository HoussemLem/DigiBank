package com.digibank.notification.service;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationStatus;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationDelivery;
import com.digibank.notification.domain.model.NotificationTemplate;
import com.digibank.notification.dto.CreateNotificationRequest;
import com.digibank.notification.dto.NotificationResponse;
import com.digibank.notification.dto.PreferenceRequest;
import com.digibank.notification.exception.BusinessValidationException;
import com.digibank.notification.repository.NotificationDeliveryRepository;
import com.digibank.notification.repository.NotificationTemplateRepository;
import com.digibank.notification.sender.DeliveryException;
import com.digibank.notification.sender.PushSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;

/** Full flow on H2: JPA mappings, idempotency, templates, preferences, senders, retries, read state. */
@SpringBootTest
@ActiveProfiles("test")
class NotificationFlowIntegrationTest {

    @Autowired
    private NotificationOrchestrator orchestrator;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private PreferenceService preferenceService;
    @Autowired
    private NotificationTemplateRepository templateRepository;
    @Autowired
    private NotificationDeliveryRepository deliveryRepository;
    @Autowired
    private JsonMapper jsonMapper;

    @MockitoSpyBean
    private PushSender pushSender;

    @BeforeEach
    void seedTemplate() {
        if (!templateRepository.existsByCodeAndChannelAndLanguage("LOAN_APPROVED", NotificationChannel.IN_APP, "fr")) {
            templateRepository.save(new NotificationTemplate("LOAN_APPROVED", NotificationType.LOAN,
                    NotificationChannel.IN_APP, "Prêt approuvé",
                    "Votre prêt {{contractNumber}} de {{amount}} a été approuvé.", "fr", true));
        }
    }

    private CreateNotificationRequest loanRequest(UUID userId) {
        CreateNotificationRequest r = new CreateNotificationRequest(userId, NotificationType.LOAN,
                NotificationPriority.HIGH, "LOAN_APPROVED", Map.of("contractNumber", "CTR-1", "amount", "15000.00"));
        r.setSourceService("loan-credit-service");
        r.setSourceEventId("evt-" + UUID.randomUUID());
        r.setEmail("client1@digibank.com");
        r.setPhoneNumber("+21620123456");
        return r;
    }

    private Map<NotificationChannel, NotificationDelivery> deliveriesOf(UUID notificationId) {
        return deliveryRepository.findByNotificationId(notificationId).stream()
                .collect(Collectors.toMap(NotificationDelivery::getChannel, Function.identity()));
    }

    @Test
    @DisplayName("Spring Boot 4 provides the Jackson 3 JsonMapper used by the Kafka consumer")
    void jsonMapperBeanExists() {
        assertNotNull(jsonMapper);
    }

    @Test
    @DisplayName("Template is rendered and copied; default channels IN_APP + EMAIL are used")
    void templateAndDefaultChannels() {
        NotificationResponse n = orchestrator.createAndDispatch(loanRequest(UUID.randomUUID()));

        assertEquals("Prêt approuvé", n.getTitle());
        assertEquals("Votre prêt CTR-1 de 15000.00 a été approuvé.", n.getMessage());
        assertNotNull(n.getTemplateId());
        assertEquals(NotificationStatus.COMPLETED, n.getStatus());

        Map<NotificationChannel, NotificationDelivery> deliveries = deliveriesOf(n.getId());
        assertEquals(2, deliveries.size(), "SMS is not a default channel, PUSH has no token");
        assertEquals(DeliveryStatus.DELIVERED, deliveries.get(NotificationChannel.IN_APP).getStatus());
        assertEquals(DeliveryStatus.SENT, deliveries.get(NotificationChannel.EMAIL).getStatus());
        assertNotNull(deliveries.get(NotificationChannel.EMAIL).getProviderMessageId());
    }

    @Test
    @DisplayName("The same event received twice creates a single notification")
    void idempotency() {
        CreateNotificationRequest request = loanRequest(UUID.randomUUID());
        NotificationResponse first = orchestrator.createAndDispatch(request);
        NotificationResponse second = orchestrator.createAndDispatch(request);

        assertEquals(first.getId(), second.getId());
        assertEquals(2, deliveryRepository.findByNotificationId(first.getId()).size());
    }

    @Test
    @DisplayName("Opt-out is respected, but CRITICAL alerts ignore it; a bad phone number fails permanently")
    void preferencesAndCriticalAlerts() {
        UUID userId = UUID.randomUUID();
        preferenceService.savePreference(userId, new PreferenceRequest(NotificationType.LOAN, NotificationChannel.EMAIL, false));
        preferenceService.savePreference(userId, new PreferenceRequest(NotificationType.FRAUD, NotificationChannel.EMAIL, false));

        NotificationResponse loan = orchestrator.createAndDispatch(loanRequest(userId));
        assertEquals(List.of(NotificationChannel.IN_APP), List.copyOf(deliveriesOf(loan.getId()).keySet()));

        CreateNotificationRequest fraud = new CreateNotificationRequest(userId, NotificationType.FRAUD,
                NotificationPriority.CRITICAL, null, Map.of());
        fraud.setTitle("Alerte fraude");
        fraud.setMessage("Opération suspecte détectée.");
        fraud.setEmail("client1@digibank.com");
        fraud.setPhoneNumber("123");
        NotificationResponse alert = orchestrator.createAndDispatch(fraud);

        Map<NotificationChannel, NotificationDelivery> deliveries = deliveriesOf(alert.getId());
        assertEquals(3, deliveries.size(), "IN_APP, EMAIL (opt-out ignored) and SMS; PUSH has no token");
        assertEquals(DeliveryStatus.SENT, deliveries.get(NotificationChannel.EMAIL).getStatus());
        NotificationDelivery sms = deliveries.get(NotificationChannel.SMS);
        assertEquals(DeliveryStatus.FAILED, sms.getStatus());
        assertEquals(1, sms.getAttemptsCount(), "invalid number: no retry");
        assertEquals(NotificationStatus.PARTIALLY_FAILED, alert.getStatus());
    }

    @Test
    @DisplayName("A temporary provider failure is retried by the scheduler and then succeeds")
    void retryAfterTemporaryFailure() {
        doThrow(DeliveryException.temporary("FCM unavailable")).doCallRealMethod().when(pushSender).send(any(), any());

        UUID userId = UUID.randomUUID();
        preferenceService.savePreference(userId, new PreferenceRequest(NotificationType.ACCOUNT, NotificationChannel.PUSH, true));
        CreateNotificationRequest request = new CreateNotificationRequest(userId, NotificationType.ACCOUNT,
                NotificationPriority.MEDIUM, null, Map.of());
        request.setTitle("Compte mis à jour");
        request.setMessage("Vos informations ont été modifiées.");
        request.setDeviceToken("device-token-0123456789");

        NotificationResponse n = orchestrator.createAndDispatch(request);
        assertEquals(NotificationStatus.PROCESSING, n.getStatus());
        NotificationDelivery push = deliveriesOf(n.getId()).get(NotificationChannel.PUSH);
        assertEquals(DeliveryStatus.PENDING, push.getStatus());
        assertEquals(1, push.getAttemptsCount());
        assertEquals("FCM unavailable", push.getLastError());
        assertTrue(push.getNextRetryAt().isAfter(LocalDateTime.now()));

        // Time travel: the retry is due now.
        push.setNextRetryAt(LocalDateTime.now().minusSeconds(1));
        deliveryRepository.save(push);
        assertTrue(orchestrator.retryDueDeliveries() >= 1);

        NotificationDelivery retried = deliveriesOf(n.getId()).get(NotificationChannel.PUSH);
        assertEquals(DeliveryStatus.SENT, retried.getStatus());
        assertEquals(2, retried.getAttemptsCount());
        assertNull(retried.getLastError());
        assertEquals(NotificationStatus.COMPLETED, notificationService.getNotificationEntity(n.getId()).getStatus());
    }

    @Test
    @DisplayName("Unread counter and mark-all-as-read")
    void readState() {
        UUID userId = UUID.randomUUID();
        NotificationResponse first = orchestrator.createAndDispatch(loanRequest(userId));
        orchestrator.createAndDispatch(loanRequest(userId));
        assertEquals(2, notificationService.countUnread(userId));

        notificationService.markAsRead(first.getId(), userId);
        assertEquals(1, notificationService.countUnread(userId));

        assertEquals(1, notificationService.markAllAsRead(userId));
        assertEquals(0, notificationService.countUnread(userId));
    }

    @Test
    @DisplayName("Unknown template without fallback text is refused")
    void unknownTemplateIsRefused() {
        CreateNotificationRequest request = new CreateNotificationRequest(UUID.randomUUID(), NotificationType.SYSTEM,
                NotificationPriority.LOW, "DOES_NOT_EXIST", Map.of());
        BusinessValidationException e = assertThrows(BusinessValidationException.class,
                () -> orchestrator.createAndDispatch(request));
        assertEquals("TEMPLATE_NOT_FOUND", e.getErrorCode());
    }
}
