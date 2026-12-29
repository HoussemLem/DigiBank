package com.digibank.notification.kafka;

import com.digibank.notification.domain.enums.AlertSeverity;
import com.digibank.notification.service.BankingAlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import java.util.UUID;

/** Persists risk signals as staff-owned cases, independently of customer message delivery. */
@Service
@ConditionalOnProperty(name = "spring.kafka.listener.auto-startup", havingValue = "true", matchIfMissing = true)
public class BankingRiskEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(BankingRiskEventConsumer.class);
    private final BankingAlertService alerts;
    private final JsonMapper mapper;
    public BankingRiskEventConsumer(BankingAlertService alerts, JsonMapper mapper) { this.alerts = alerts; this.mapper = mapper; }

    @KafkaListener(topics = "${notification.kafka.topic.anomaly-detected:anomaly-detected}",
            groupId = "${spring.kafka.consumer.group-id:notification-alert-service}-alerts")
    public void onAnomalyDetected(String payload) {
        consume(payload, "risk-monitor", "RISK_SIGNAL", "Banking risk signal");
    }

    @KafkaListener(topics = "${notification.kafka.topic.payment-failed:payment-failed}",
            groupId = "${spring.kafka.consumer.group-id:notification-alert-service}-alerts")
    public void onPaymentFailed(String payload) {
        consume(payload, "card-payment-service", "PAYMENT_FAILURE", "Card payment declined");
    }

    private void consume(String payload, String source, String defaultCategory, String defaultTitle) {
        try {
            RiskSignal e = mapper.readValue(payload, RiskSignal.class);
            if (e == null || e.description() == null || e.description().isBlank()) { log.warn("Risk signal skipped: description is required"); return; }
            AlertSeverity severity;
            try { severity = e.severity() == null ? AlertSeverity.MEDIUM : AlertSeverity.valueOf(e.severity().trim().toUpperCase()); }
            catch (IllegalArgumentException ex) { severity = AlertSeverity.MEDIUM; }
            String category = e.category() == null || e.category().isBlank() ? defaultCategory : e.category().trim().toUpperCase();
            String title = e.title() == null || e.title().isBlank() ? defaultTitle : e.title().trim();
            alerts.recordSignal(e.eventId(), source, category, title, e.description(), severity, e.accountId(), parseUuid(e.userId()));
        } catch (RuntimeException ex) { log.error("Risk signal could not be recorded: {}", ex.getMessage(), ex); }
    }
    private static UUID parseUuid(String value) { try { return value == null ? null : UUID.fromString(value); } catch (IllegalArgumentException ex) { return null; } }
    private record RiskSignal(String eventId, Long accountId, String userId, String severity, String category, String title, String description) { }
}
