package com.digibank.kyc.exception;

/**
 * Exception levée lorsqu'une opération ou transition de statut KYC n'est pas autorisée dans l'état actuel.
 */
public class InvalidKycStateException extends RuntimeException {

    public InvalidKycStateException(String message) {
        super(message);
    }
}
