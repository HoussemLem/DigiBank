package com.bank.cardpayment.service;

import com.bank.cardpayment.dto.PaymentRequest;
import com.bank.cardpayment.entity.Card;
import com.bank.cardpayment.entity.Payment;
import com.bank.cardpayment.entity.PaymentStatus;
import com.bank.cardpayment.exception.ResourceNotFoundException;
import com.bank.cardpayment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CardService cardService;
    private final BankAccountGateway bankAccountGateway;

    @Autowired(required = false)
    private KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topics.payment-completed:payment-completed}")
    private String paymentCompletedTopic;

    @Value("${app.kafka.topics.payment-failed:payment-failed}")
    private String paymentFailedTopic;

    @Value("${app.alerting.high-value-payment-threshold:5000}")
    private BigDecimal highValuePaymentThreshold;

    @Transactional(readOnly = true)
    public List<Payment> findAll() {
        return paymentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Payment findById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Payment> findByCard(Long cardId) {
        return paymentRepository.findByCardId(cardId);
    }

    public Payment create(PaymentRequest req) {
        Card card = cardService.findById(req.getCardId());

        Payment payment = new Payment();
        payment.setReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setCard(card);
        payment.setAmount(req.getAmount());
        payment.setCurrency(req.getCurrency());
        payment.setMerchantName(req.getMerchantName());
        payment.setStatus(PaymentStatus.PENDING);

        if (payment.authorize()) {
            String limitFailure = checkCumulativeLimits(card, req.getAmount());
            if (limitFailure != null) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(limitFailure);
            }
        }

        if (payment.getStatus() == PaymentStatus.PENDING) {
            try {
                bankAccountGateway.reserveFunds(
                        card.getAccountId(), req.getAmount(), payment.getReference(), req.getCurrency());
            } catch (IllegalStateException ex) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(ex.getMessage());
            }
        }
        Payment saved = paymentRepository.save(payment);
        if (saved.getStatus() == PaymentStatus.FAILED) publishPaymentFailed(saved);
        return saved;
    }

    public Payment confirm(Long id) {
        Payment payment = findById(id);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException("Seul un paiement PENDING peut être confirmé");
        }
        bankAccountGateway.captureFunds(payment.getReference());
        payment.confirm();
        Payment saved = paymentRepository.save(payment);
        publishPaymentCompleted(saved.getReference());
        return saved;
    }

    public Payment cancel(Long id) {
        Payment payment = findById(id);
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Un paiement COMPLETED ne peut pas être annulé");
        }
        if (payment.getStatus() == PaymentStatus.PENDING) {
            bankAccountGateway.releaseFunds(payment.getReference());
        }
        payment.cancel();
        return paymentRepository.save(payment);
    }

    public void delete(Long id) {
        paymentRepository.delete(findById(id));
    }

    private void publishPaymentCompleted(String reference) {
        if (kafkaTemplate == null) {
            return;
        }
        try {
            kafkaTemplate.send(paymentCompletedTopic, reference, "{\"reference\":\"" + reference + "\"}");
        } catch (Exception e) {
            log.warn("Failed publishing payment-completed event for {}: {}", reference, e.getMessage());
        }
    }

    /** A declined card payment becomes a reviewable risk signal in notification-alert-service. */
    private void publishPaymentFailed(Payment payment) {
        if (kafkaTemplate == null) return;
        try {
            long recentDeclines = paymentRepository.countByCardIdAndStatusAndCreatedAtAfter(
                    payment.getCard().getId(), PaymentStatus.FAILED, LocalDateTime.now().minusHours(24));
            String severity = recentDeclines >= 3 ? "CRITICAL" : payment.getAmount() != null && highValuePaymentThreshold != null
                    && payment.getAmount().compareTo(highValuePaymentThreshold) >= 0 ? "HIGH" : "MEDIUM";
            String description = "Card payment " + payment.getReference() + " was declined. Amount: "
                    + payment.getAmount() + " " + payment.getCurrency() + ". Merchant: "
                    + (payment.getMerchantName() == null ? "unknown" : payment.getMerchantName())
                    + ". Reason: " + (payment.getFailureReason() == null ? "not provided" : payment.getFailureReason())
                    + ". Declines on this card in the last 24 hours: " + recentDeclines;
            String payload = "{\"eventId\":\"" + jsonEscape(payment.getReference()) + "\",\"accountId\":"
                    + payment.getCard().getAccountId() + ",\"severity\":\"" + severity
                    + "\",\"category\":\"PAYMENT_FAILURE\",\"title\":\"Card payment declined\",\"description\":\""
                    + jsonEscape(description) + "\"}";
            kafkaTemplate.send(paymentFailedTopic, payment.getReference(), payload);
        } catch (Exception e) {
            log.warn("Failed publishing declined-payment risk signal for {}: {}", payment.getReference(), e.getMessage());
        }
    }

    private String checkCumulativeLimits(Card card, BigDecimal amount) {
        LocalDateTime now = LocalDateTime.now();
        List<PaymentStatus> counted = List.of(PaymentStatus.PENDING, PaymentStatus.COMPLETED);
        if (card.getDailyLimit() != null) {
            BigDecimal today = paymentRepository.sumSpendSince(card.getId(), counted, now.toLocalDate().atStartOfDay());
            if (today.add(amount).compareTo(card.getDailyLimit()) > 0) {
                return "Cumulative daily card limit exceeded: " + today.add(amount) + " / " + card.getDailyLimit();
            }
        }
        if (card.getMonthlyLimit() != null) {
            BigDecimal month = paymentRepository.sumSpendSince(card.getId(), counted, now.toLocalDate().withDayOfMonth(1).atStartOfDay());
            if (month.add(amount).compareTo(card.getMonthlyLimit()) > 0) {
                return "Cumulative monthly card limit exceeded: " + month.add(amount) + " / " + card.getMonthlyLimit();
            }
        }
        return null;
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
    }
}
