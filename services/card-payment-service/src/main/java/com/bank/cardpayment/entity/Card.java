package com.bank.cardpayment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cards")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 16)
    private String cardNumber;

    @Column(nullable = false)
    private Long accountId;

    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false)
    private String holderName;

    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardStatus status = CardStatus.PENDING;

    private BigDecimal dailyLimit;
    private BigDecimal monthlyLimit;
    private boolean onlinePaymentEnabled;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "card_type_id")
    private CardType cardType;

    public void activate() {
        this.status = CardStatus.ACTIVE;
    }

    public void block(String reason) {
        this.status = CardStatus.BLOCKED;
    }

    public void unblock() {
        this.status = CardStatus.ACTIVE;
    }

    public void setLimits(BigDecimal daily, BigDecimal monthly) {
        this.dailyLimit = daily;
        this.monthlyLimit = monthly;
    }

    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDate.now());
    }
}