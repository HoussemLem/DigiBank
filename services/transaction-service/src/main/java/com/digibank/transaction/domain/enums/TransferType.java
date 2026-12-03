package com.digibank.transaction.domain.enums;

/** INTERNAL = between two accounts of the same client, EXTERNAL = to another DigiBank client. */
public enum TransferType {
    INTERNAL_TRANSFER,
    EXTERNAL_TRANSFER
}
