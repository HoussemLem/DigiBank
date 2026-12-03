package tn.esprit.bankaccount.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.bankaccount.exception.ResourceNotFoundException;
import tn.esprit.bankaccount.service.AccountOperationsService;
import tn.esprit.bankaccount.service.AccountService;

/**
 * Inbound events. Payloads are read as JSON strings so that a producer on another team never breaks
 * our deserialiser; a malformed message is logged and skipped. Every handler is idempotent.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AccountEventListener {

    private final ObjectMapper mapper;
    private final AccountService accountService;
    private final AccountOperationsService operations;

    @Value("${app.default-currency:TND}")
    private String defaultCurrency;

    @KafkaListener(topics = "${app.kafka.topics.kyc-verified}")
    public void onKycVerified(String payload) {
        KycVerifiedEvent e = read(payload, KycVerifiedEvent.class);
        if (e == null || e.userId() == null) {
            return;
        }
        if (e.status() != null && !"VERIFIED".equalsIgnoreCase(e.status())) {
            log.info("KycVerified ignored for user {} (status={})", e.userId(), e.status());
            return;
        }
        accountService.openDefaultAccountIfAbsent(e.userId(), defaultCurrency);
    }

    @KafkaListener(topics = "${app.kafka.topics.user-status-changed}")
    public void onUserStatusChanged(String payload) {
        UserStatusChangedEvent e = read(payload, UserStatusChangedEvent.class);
        if (e == null || e.userId() == null || e.newStatus() == null) {
            return;
        }
        switch (e.newStatus().toUpperCase()) {
            case "SUSPENDED", "BLOCKED", "DISABLED" -> operations.freezeAccountsOfUser(e.userId(), e.newStatus());
            case "ACTIVE" -> operations.unfreezeAccountsOfUser(e.userId());
            default -> log.info("UserStatusChanged ignored (status={})", e.newStatus());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-completed}")
    public void onPaymentCompleted(String payload) {
        PaymentCompletedEvent e = read(payload, PaymentCompletedEvent.class);
        if (e == null || e.reference() == null) {
            return;
        }
        try {
            operations.captureFunds(e.reference());
        } catch (ResourceNotFoundException ex) {
            log.warn("PaymentCompleted for unknown reservation '{}'", e.reference());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.loan-approved}")
    public void onLoanApproved(String payload) {
        LoanApprovedEvent e = read(payload, LoanApprovedEvent.class);
        if (e == null || e.loanId() == null || e.accountId() == null || e.amount() == null) {
            log.warn("LoanApproved ignored: loanId, accountId and amount are required");
            return;
        }
        operations.credit(e.accountId(), e.amount(), "LOAN-" + e.loanId(), e.currency());
    }

    @KafkaListener(topics = "${app.kafka.topics.anomaly-detected}")
    public void onAnomalyDetected(String payload) {
        AnomalyDetectedEvent e = read(payload, AnomalyDetectedEvent.class);
        if (e == null || e.accountId() == null) {
            return;
        }
        operations.flagAnomaly(e.accountId(), e.severity(), e.description());
    }

    private <T> T read(String payload, Class<T> type) {
        try {
            return mapper.readValue(payload, type);
        } catch (JsonProcessingException ex) {
            log.error("Malformed {} payload skipped: {}", type.getSimpleName(), payload, ex);
            return null;
        }
    }
}
