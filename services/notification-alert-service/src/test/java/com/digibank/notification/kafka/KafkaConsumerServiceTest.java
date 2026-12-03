package com.digibank.notification.kafka;

import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.dto.CreateNotificationRequest;
import com.digibank.notification.kafka.events.LoanApprovedEvent;
import com.digibank.notification.kafka.events.NotificationRequestedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class KafkaConsumerServiceTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    @DisplayName("LoanApproved JSON from loan-credit-service (numeric applicantId) maps to a LOAN notification")
    void loanApprovedMapping() {
        String payload = """
                {"eventId":"e-1","reference":"LOAN-2026-0001","applicationId":4,"loanItemId":7,
                 "applicantId":1,"accountId":3,"contractNumber":"CTR-0007","amount":15000.00,
                 "timestamp":[2026,12,3,10,0,0]}
                """;
        LoanApprovedEvent event = jsonMapper.readValue(payload, LoanApprovedEvent.class);
        CreateNotificationRequest request = KafkaConsumerService.fromLoanApproved(event);

        assertNotNull(request);
        assertEquals(NotificationType.LOAN, request.getType());
        assertEquals(NotificationPriority.HIGH, request.getPriority());
        assertEquals("LOAN_APPROVED", request.getTemplateCode());
        assertEquals("loan-credit-service", request.getSourceService());
        assertEquals("e-1", request.getSourceEventId());
        assertEquals("CTR-0007", request.getVariables().get("contractNumber"));
        assertEquals("15000.00", request.getVariables().get("amount"));
        assertEquals(UserIdMapper.toUuid("1"), request.getUserId());
    }

    @Test
    @DisplayName("Generic notification-requests event keeps the Keycloak UUID and the addresses")
    void notificationRequestedMapping() {
        UUID keycloakId = UUID.randomUUID();
        String payload = """
                {"eventId":"trx-9","sourceService":"transaction-service","userId":"%s","type":"TRANSACTION",
                 "priority":"HIGH","templateCode":"TRANSACTION_COMPLETED","variables":{"amount":"250.00"},
                 "email":"client1@digibank.com","unknownField":true}
                """.formatted(keycloakId);
        NotificationRequestedEvent event = jsonMapper.readValue(payload, NotificationRequestedEvent.class);
        CreateNotificationRequest request = KafkaConsumerService.fromNotificationRequested(event);

        assertNotNull(request);
        assertEquals(keycloakId, request.getUserId());
        assertEquals(NotificationType.TRANSACTION, request.getType());
        assertEquals("client1@digibank.com", request.getEmail());
        assertEquals("250.00", request.getVariables().get("amount"));
    }

    @Test
    @DisplayName("Events without user or type are rejected")
    void incompleteEventsAreSkipped() {
        assertNull(KafkaConsumerService.fromNotificationRequested(new NotificationRequestedEvent()));
        assertNull(KafkaConsumerService.fromLoanApproved(new LoanApprovedEvent()));
    }

    @Test
    @DisplayName("UserIdMapper keeps UUIDs and maps numeric ids to a stable UUID")
    void userIdMapping() {
        UUID id = UUID.randomUUID();
        assertEquals(id, UserIdMapper.toUuid(id.toString()));
        assertEquals(UserIdMapper.toUuid("42"), UserIdMapper.toUuid("42"));
        assertNotEquals(UserIdMapper.toUuid("42"), UserIdMapper.toUuid("43"));
        assertNull(UserIdMapper.toUuid(" "));
    }
}
