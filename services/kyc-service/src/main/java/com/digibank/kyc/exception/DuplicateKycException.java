package com.digibank.kyc.exception;

/**
 * Exception levée lorsqu'un utilisateur possède déjà une demande KYC.
 */
public class DuplicateKycException extends RuntimeException {

    public DuplicateKycException(String message) {
        super(message);
    }
}
