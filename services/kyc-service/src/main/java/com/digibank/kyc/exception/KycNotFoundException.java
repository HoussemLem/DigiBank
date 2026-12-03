package com.digibank.kyc.exception;

/**
 * Exception levée lorsqu'une demande KYC demandée est introuvable.
 */
public class KycNotFoundException extends RuntimeException {

    public KycNotFoundException(String message) {
        super(message);
    }
}
