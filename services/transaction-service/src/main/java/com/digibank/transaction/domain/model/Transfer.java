package com.digibank.transaction.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import com.digibank.transaction.domain.enums.TransferStatus;
import com.digibank.transaction.domain.enums.TransferType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A transfer order (virement) from one account to another.
 * sourceAccountId / targetAccountId / clientId are IDs owned by other microservices:
 * no foreign key, no @ManyToOne across services.
 */
@Entity
@Table(name = "transfers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Business reference, also used as idempotency key with Bank Account. */
    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(name = "idempotency_key", unique = true, length = 120)
    private String idempotencyKey;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(nullable = false)
    private Long sourceAccountId;   // -> Bank Account service

    @Column(nullable = false)
    private Long targetAccountId;   // -> Bank Account service

    @Column(name = "recipient_user_id")
    private Long recipientUserId;

    @Column(nullable = false, length = 64)
    private String clientId;        // -> Customer service (Keycloak id)

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransferType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransferStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    /** 1 transfer is validated by 1..* checks (composition). */
    @OneToMany(mappedBy = "transfer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonIgnore
    private List<TransferValidation> validations = new ArrayList<>();

    /** 1 transfer is tracked by 1..* status changes (composition). */
    @OneToMany(mappedBy = "transfer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonIgnore
    private List<TransferStatusHistory> statusHistory = new ArrayList<>();

    public void addValidation(TransferValidation validation) {
        validation.setTransfer(this);
        validations.add(validation);
    }

    /** Changes the status and records the change in the history. */
    public void changeStatus(TransferStatus newStatus, String comment) {
        TransferStatusHistory history = TransferStatusHistory.builder()
                .oldStatus(this.status)
                .newStatus(newStatus)
                .comment(comment)
                .changeDate(LocalDateTime.now())
                .transfer(this)
                .build();
        statusHistory.add(history);
        this.status = newStatus;
    }
}
