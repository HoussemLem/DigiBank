package com.digibank.loancredit.kafka;

import com.digibank.loancredit.kafka.events.KycVerifiedEvent;
import com.digibank.loancredit.kafka.events.UserStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "spring.kafka.listener.auto-startup", havingValue = "true", matchIfMissing = true)
public class KafkaConsumerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);

    @KafkaListener(topics = "${loan.kafka.topic.kyc-verified:kyc-verified}", groupId = "${spring.kafka.consumer.group-id:loan-credit-service}")
    public void handleKycVerified(KycVerifiedEvent event) {
        log.info("Received KycVerified event for userId: {}, status: {}", event.getUserId(), event.getStatus());
        // Can be used to cache or trigger eligibility updates on pending applications if needed
    }

    @KafkaListener(topics = "${loan.kafka.topic.user-status-changed:user-status-changed}", groupId = "${spring.kafka.consumer.group-id:loan-credit-service}")
    public void handleUserStatusChanged(UserStatusChangedEvent event) {
        log.info("Received UserStatusChanged event for userId: {}, old: {}, new: {}",
                event.getUserId(), event.getOldStatus(), event.getNewStatus());
    }
}
