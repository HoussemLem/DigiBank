package com.digibank.transaction.domain.model;

import jakarta.persistence.*;
import lombok.*;
import com.digibank.transaction.domain.enums.TransferStatus;

import java.time.LocalDateTime;

/** Keeps every status change of a transfer (audit trail). */
@Entity
@Table(name = "transfer_status_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransferStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TransferStatus oldStatus;   // null for the first status

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransferStatus newStatus;

    private String comment;

    @Column(nullable = false)
    private LocalDateTime changeDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transfer_id", nullable = false)
    private Transfer transfer;
}
