package com.bank.cardpayment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "card_status_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CardStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private CardStatus oldStatus;

    @Enumerated(EnumType.STRING)
    private CardStatus newStatus;

    private String reason;
    private Long changedBy;
    private LocalDateTime changeDate;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "card_id")
    private Card card;
}