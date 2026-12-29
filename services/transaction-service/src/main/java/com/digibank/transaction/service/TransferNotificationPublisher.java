package com.digibank.transaction.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

/** Sends the recipient inbox notification after the transfer transaction commits. */
@Component
@RequiredArgsConstructor
@Slf4j
public class TransferNotificationPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    @Value("${app.kafka.topics.notification-requests:notification-requests}")
    private String notificationRequestsTopic;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onTransferCompleted(TransferCompletedEvent event) {
        Map<String, Object> notification = Map.of(
                "eventId", "transfer-received-" + event.reference(),
                "sourceService", "transaction-service",
                "userId", String.valueOf(event.recipientUserId()),
                "type", "TRANSACTION",
                "priority", "MEDIUM",
                "templateCode", "TRANSFER_RECEIVED",
                "title", "Money received",
                "message", "You received " + event.amount().toPlainString() + " " + event.currency()
                        + ". Transfer reference: " + event.reference() + ".",
                "variables", Map.of("amount", event.amount().toPlainString(), "currency", event.currency(), "reference", event.reference())
        );
        try {
            kafka.send(notificationRequestsTopic, String.valueOf(event.recipientUserId()), mapper.writeValueAsString(notification));
            log.info("Recipient notification queued for transfer {}", event.reference());
        } catch (JsonProcessingException | RuntimeException e) {
            log.error("Could not queue recipient notification for transfer {}", event.reference(), e);
        }
    }
}
