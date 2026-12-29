package com.digibank.transaction.domain.enums;

/**
 * Life cycle of a transfer:
 * PENDING -> VALIDATED -> COMPLETED
 * PENDING -> REJECTED   (a check failed)
 * PENDING / VALIDATED -> CANCELLED (by the client)
 * VALIDATED -> FAILED   (Bank Account error during execution)
 */
public enum TransferStatus {
    PENDING,
    AWAITING_APPROVAL,
    VALIDATED,
    COMPLETED,
    REJECTED,
    CANCELLED,
    FAILED
}
