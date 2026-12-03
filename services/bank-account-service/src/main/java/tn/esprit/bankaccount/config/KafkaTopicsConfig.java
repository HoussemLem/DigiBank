package tn.esprit.bankaccount.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

/** Creates the topics on a local broker if missing (in production the platform team owns them). */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    KafkaAdmin.NewTopics bankAccountTopics(
            @Value("${app.kafka.topics.account-opened}") String accountOpened,
            @Value("${app.kafka.topics.kyc-verified}") String kycVerified,
            @Value("${app.kafka.topics.user-status-changed}") String userStatusChanged,
            @Value("${app.kafka.topics.payment-completed}") String paymentCompleted,
            @Value("${app.kafka.topics.loan-approved}") String loanApproved,
            @Value("${app.kafka.topics.anomaly-detected}") String anomalyDetected) {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(accountOpened).partitions(1).replicas(1).build(),
                TopicBuilder.name(kycVerified).partitions(1).replicas(1).build(),
                TopicBuilder.name(userStatusChanged).partitions(1).replicas(1).build(),
                TopicBuilder.name(paymentCompleted).partitions(1).replicas(1).build(),
                TopicBuilder.name(loanApproved).partitions(1).replicas(1).build(),
                TopicBuilder.name(anomalyDetected).partitions(1).replicas(1).build());
    }
}
