package com.digibank.loancredit.kafka;

import com.digibank.loancredit.kafka.events.LoanApprovedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducerService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${loan.kafka.topic.loan-approved:loan-approved}")
    private String loanApprovedTopic;

    public KafkaProducerService(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public boolean publishLoanApproved(LoanApprovedEvent event) {
        try {
            log.info("Publishing LoanApproved event to topic {}: reference={}", loanApprovedTopic, event.getReference());
            kafkaTemplate.send(loanApprovedTopic, event.getReference(), event);
            return true;
        } catch (Exception e) {
            log.error("Failed to publish LoanApproved event: {}", e.getMessage(), e);
            return false;
        }
    }
}
