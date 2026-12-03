package tn.esprit.bankaccount.event;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Sends domain events to Kafka only AFTER the database transaction committed,
 * so a rolled-back account is never announced.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AccountEventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    @Value("${app.kafka.topics.account-opened:account-opened}")
    private String accountOpenedTopic;

    @Value("${app.kafka.topics.notification-requests:notification-requests}")
    private String notificationRequestsTopic;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAccountOpened(AccountOpenedEvent event) {
        try {
            kafka.send(accountOpenedTopic, String.valueOf(event.accountId()), mapper.writeValueAsString(event));
            log.info("AccountOpened published for account {}", event.accountId());

            Map<String, Object> notification = Map.of(
                    "eventId", "account-opened-" + event.accountId(),
                    "userId", String.valueOf(event.ownerId()),
                    "type", "ACCOUNT",
                    "priority", "MEDIUM",
                    "sourceService", "bank-account-service",
                    "title", "Compte bancaire ouvert",
                    "message", "Votre compte " + event.accountNumber() + " (" + event.currency() + ") est maintenant actif."
            );
            kafka.send(notificationRequestsTopic, String.valueOf(event.ownerId()), mapper.writeValueAsString(notification));
        } catch (JsonProcessingException e) {
            log.error("Could not serialise AccountOpened for account {}", event.accountId(), e);
        } catch (RuntimeException e) {
            log.warn("Could not publish Kafka event for account {}: {}", event.accountId(), e.getMessage());
        }
    }
}
