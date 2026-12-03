package com.bank.cardpayment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    private String merchantName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    private LocalDateTime paymentDate;
    private String failureReason;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "card_id")
    private Card card;

    public boolean authorize() {
        if (card.getStatus() != CardStatus.ACTIVE) {
            failureReason = "Carte non active";
            status = PaymentStatus.FAILED;
            return false;
        }
        if (card.isExpired()) {
            failureReason = "Carte expirée";
            status = PaymentStatus.FAILED;
            return false;
        }
        if (!card.isOnlinePaymentEnabled()) {
            failureReason = "Paiement en ligne désactivé";
            status = PaymentStatus.FAILED;
            return false;
        }
        if (card.getDailyLimit() != null && amount.compareTo(card.getDailyLimit()) > 0) {
            failureReason = "Plafond journalier dépassé";
            status = PaymentStatus.FAILED;
            return false;
        }
        return true;
    }

    public void confirm() {
        this.status = PaymentStatus.COMPLETED;
        this.paymentDate = LocalDateTime.now();
        this.failureReason = null;
    }

    public void cancel() {
        this.status = PaymentStatus.CANCELLED;
    }
}