package tn.esprit.bankaccount.event;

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

    @Value("${app.kafka.topics.account-opened}")
    private String accountOpenedTopic;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAccountOpened(AccountOpenedEvent event) {
        try {
            kafka.send(accountOpenedTopic, String.valueOf(event.accountId()), mapper.writeValueAsString(event));
            log.info("AccountOpened published for account {}", event.accountId());
        } catch (JsonProcessingException e) {
            log.error("Could not serialise AccountOpened for account {}", event.accountId(), e);
        }
    }
}
