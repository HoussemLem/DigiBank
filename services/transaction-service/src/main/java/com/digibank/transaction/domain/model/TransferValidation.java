package com.digibank.transaction.domain.model;

import jakarta.persistence.*;
import lombok.*;
import com.digibank.transaction.domain.enums.ValidationType;

import java.time.LocalDateTime;

/** One check performed before executing a transfer (balance, daily limit, ...). */
@Entity
@Table(name = "transfer_validations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransferValidation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ValidationType checkType;

    @Column(nullable = false)
    private boolean passed;

    private String reason;

    @Column(nullable = false)
    private LocalDateTime validatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transfer_id", nullable = false)
    private Transfer transfer;
}
