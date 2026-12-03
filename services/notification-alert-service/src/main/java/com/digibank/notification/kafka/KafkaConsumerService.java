package com.digibank.notification.kafka;

import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.dto.CreateNotificationRequest;
import com.digibank.notification.dto.NotificationResponse;
import com.digibank.notification.kafka.events.LoanApprovedEvent;
import com.digibank.notification.kafka.events.NotificationRequestedEvent;
import com.digibank.notification.service.NotificationOrchestrator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns events of the other services into notifications. Payloads are read as JSON text, so the
 * producer's Java class names (type headers) do not matter. A message that cannot be processed is
 * logged and skipped: it is never redelivered in a loop. Duplicates are absorbed by the idempotency key.
 */
@Service
@ConditionalOnProperty(name = "spring.kafka.listener.auto-startup", havingValue = "true", matchIfMissing = true)
public class KafkaConsumerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);

    private final NotificationOrchestrator orchestrator;
    private final JsonMapper jsonMapper;

    public KafkaConsumerService(NotificationOrchestrator orchestrator, JsonMapper jsonMapper) {
        this.orchestrator = orchestrator;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "${notification.kafka.topic.loan-approved:loan-approved}",
            groupId = "${spring.kafka.consumer.group-id:notification-alert-service}")
    public void handleLoanApproved(String payload) {
        try {
            LoanApprovedEvent event = jsonMapper.readValue(payload, LoanApprovedEvent.class);
            CreateNotificationRequest request = fromLoanApproved(event);
            if (request == null) {
                log.warn("LoanApproved event skipped: no applicantId (eventId={})", event.getEventId());
                return;
            }
            NotificationResponse created = orchestrator.createAndDispatch(request);
            log.info("LoanApproved {} -> notification {} ({})", event.getReference(), created.getId(), created.getStatus());
        } catch (RuntimeException e) {
            log.error("LoanApproved event could not be processed, skipped: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "${notification.kafka.topic.notification-requests:notification-requests}",
            groupId = "${spring.kafka.consumer.group-id:notification-alert-service}")
    public void handleNotificationRequested(String payload) {
        try {
            NotificationRequestedEvent event = jsonMapper.readValue(payload, NotificationRequestedEvent.class);
            CreateNotificationRequest request = fromNotificationRequested(event);
            if (request == null) {
                log.warn("NotificationRequested event skipped: userId and type are required (eventId={})", event.getEventId());
                return;
            }
            NotificationResponse created = orchestrator.createAndDispatch(request);
            log.info("NotificationRequested {} from {} -> notification {} ({})", event.getEventId(),
                    event.getSourceService(), created.getId(), created.getStatus());
        } catch (RuntimeException e) {
            log.error("NotificationRequested event could not be processed, skipped: {}", e.getMessage(), e);
        }
    }

    static CreateNotificationRequest fromLoanApproved(LoanApprovedEvent event) {
        if (event.getApplicantId() == null || event.getApplicantId().isBlank()) {
            return null;
        }
        if (!UserIdMapper.isUuid(event.getApplicantId())) {
            log.warn("LoanApproved carries a non-UUID applicantId ({}); mapped to a derived UUID. "
                    + "Align user ids with Keycloak 'sub' across services.", event.getApplicantId());
        }
        Map<String, Object> variables = new HashMap<>();
        variables.put("contractNumber", event.getContractNumber());
        variables.put("reference", event.getReference());
        variables.put("amount", event.getAmount() != null ? event.getAmount().toPlainString() : null);
        variables.put("accountId", event.getAccountId());

        CreateNotificationRequest request = new CreateNotificationRequest(
                UserIdMapper.toUuid(event.getApplicantId()),
                NotificationType.LOAN,
                NotificationPriority.HIGH,
                "LOAN_APPROVED",
                variables);
        request.setSourceService("loan-credit-service");
        request.setSourceEventId(event.getEventId() != null ? event.getEventId() : event.getReference());
        request.setTitle("Prêt approuvé");
        request.setMessage("Votre demande de prêt " + nullToEmpty(event.getReference()) + " a été approuvée.");
        return request;
    }

    static CreateNotificationRequest fromNotificationRequested(NotificationRequestedEvent event) {
        if (event.getUserId() == null || event.getUserId().isBlank() || event.getType() == null) {
            return null;
        }
        CreateNotificationRequest request = new CreateNotificationRequest(
                UserIdMapper.toUuid(event.getUserId()),
                event.getType(),
                event.getPriority() != null ? event.getPriority() : NotificationPriority.MEDIUM,
                event.getTemplateCode(),
                event.getVariables());
        request.setLanguage(event.getLanguage());
        request.setTitle(event.getTitle());
        request.setMessage(event.getMessage());
        request.setSourceService(event.getSourceService());
        request.setSourceEventId(event.getEventId());
        request.setEmail(event.getEmail());
        request.setPhoneNumber(event.getPhoneNumber());
        request.setDeviceToken(event.getDeviceToken());
        return request;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
