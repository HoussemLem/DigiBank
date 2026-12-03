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

    @KafkaListener(topics = "${app.kafka.topics.kyc-verified:kyc-verified}")
    public void onKycVerified(String payload) {
        KycVerifiedEvent e = read(payload, KycVerifiedEvent.class);
        Long userId = e != null ? parseUserId(e.userId()) : null;
        if (e == null || userId == null) {
            return;
        }
        if (e.status() != null && !"VERIFIED".equalsIgnoreCase(e.status())) {
            log.info("KycVerified ignored for user {} (status={})", e.userId(), e.status());
            return;
        }
        try {
            accountService.openDefaultAccountIfAbsent(userId, defaultCurrency);
        } catch (RuntimeException ex) {
            log.error("Failed handling KycVerified for user {}: {}", e.userId(), ex.getMessage());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.user-status-changed:user-status-changed}")
    public void onUserStatusChanged(String payload) {
        UserStatusChangedEvent e = read(payload, UserStatusChangedEvent.class);
        Long userId = e != null ? parseUserId(e.userId()) : null;
        if (e == null || userId == null || e.newStatus() == null) {
            return;
        }
        switch (e.newStatus().toUpperCase()) {
            case "SUSPENDED", "BLOCKED", "DISABLED" -> operations.freezeAccountsOfUser(userId, e.newStatus());
            case "ACTIVE" -> operations.unfreezeAccountsOfUser(userId);
            default -> log.info("UserStatusChanged ignored (status={})", e.newStatus());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-completed:payment-completed}")
    public void onPaymentCompleted(String payload) {
        PaymentCompletedEvent e = read(payload, PaymentCompletedEvent.class);
        if (e == null || e.reference() == null) {
            return;
        }
        try {
            operations.captureFunds(e.reference());
        } catch (ResourceNotFoundException ex) {
            log.warn("PaymentCompleted for unknown reservation '{}'", e.reference());
        } catch (RuntimeException ex) {
            log.warn("PaymentCompleted skipped for '{}': {}", e.reference(), ex.getMessage());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.loan-approved:loan-approved}")
    public void onLoanApproved(String payload) {
        LoanApprovedEvent e = read(payload, LoanApprovedEvent.class);
        String creditRef = e != null ? e.resolvedCreditReference() : null;
        if (e == null || creditRef == null || e.accountId() == null || e.amount() == null) {
            log.warn("LoanApproved ignored: reference/loanId, accountId and amount are required");
            return;
        }
        try {
            operations.credit(e.accountId(), e.amount(), creditRef, e.currency());
            log.info("LoanApproved credited account {} with {} (ref={})", e.accountId(), e.amount(), creditRef);
        } catch (RuntimeException ex) {
            log.error("Could not credit account {} for loan {}: {}", e.accountId(), creditRef, ex.getMessage());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.anomaly-detected:anomaly-detected}")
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

    private static Long parseUserId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {
            if (trimmed.matches(".*\\d+$")) {
                String digits = trimmed.replaceAll("\\D+", "");
                if (!digits.isBlank()) {
                    try {
                        return Long.parseLong(digits);
                    } catch (NumberFormatException ignored2) {
                        // fall through
                    }
                }
            }
            long hash = trimmed.hashCode();
            return hash == Long.MIN_VALUE ? 1L : Math.abs(hash);
        }
    }
}
