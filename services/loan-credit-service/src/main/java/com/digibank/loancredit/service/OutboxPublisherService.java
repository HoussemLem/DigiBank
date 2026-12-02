package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.OutboxStatus;
import com.digibank.loancredit.domain.model.OutboxEvent;
import com.digibank.loancredit.kafka.KafkaProducerService;
import com.digibank.loancredit.kafka.events.LoanApprovedEvent;
import com.digibank.loancredit.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxPublisherService {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherService.class);

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaProducerService kafkaProducerService;
    private final ObjectMapper objectMapper;

    public OutboxPublisherService(OutboxEventRepository outboxEventRepository,
                                  KafkaProducerService kafkaProducerService,
                                  ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaProducerService = kafkaProducerService;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public OutboxEvent createOutboxEvent(String aggregateType, String aggregateId, String eventType, Object payload) {
        try {
            String jsonPayload = objectMapper.writeValueAsString(payload);
            String idempotencyKey = UUID.randomUUID().toString();
            OutboxEvent event = new OutboxEvent(aggregateType, aggregateId, eventType, idempotencyKey, jsonPayload);
            return outboxEventRepository.save(event);
        } catch (Exception e) {
            log.error("Failed to serialize outbox event payload: {}", e.getMessage(), e);
            throw new RuntimeException("Outbox serialization failure", e);
        }
    }

    @Scheduled(fixedDelayString = "${loan.outbox.poll-delay-ms:5000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        if (pending.isEmpty()) {
            return;
        }

        log.debug("Found {} pending outbox events to publish", pending.size());
        for (OutboxEvent event : pending) {
            try {
                if ("LoanApproved".equalsIgnoreCase(event.getEventType())) {
                    LoanApprovedEvent loanEvent = objectMapper.readValue(event.getPayload(), LoanApprovedEvent.class);
                    boolean sent = kafkaProducerService.publishLoanApproved(loanEvent);
                    if (sent) {
                        event.markSent();
                    } else {
                        event.markFailed("Kafka publish failed (broker unreachable or error)");
                    }
                } else {
                    event.markSent();
                }
            } catch (Exception e) {
                log.error("Error processing outbox event {}: {}", event.getId(), e.getMessage());
                event.markFailed(e.getMessage());
            }
            outboxEventRepository.save(event);
        }
    }

    @Transactional
    public int retryFailedEvents() {
        List<OutboxEvent> failed = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.FAILED);
        for (OutboxEvent event : failed) {
            event.setStatus(OutboxStatus.PENDING);
            event.setRetryCount(0);
        }
        outboxEventRepository.saveAll(failed);
        return failed.size();
    }
}
