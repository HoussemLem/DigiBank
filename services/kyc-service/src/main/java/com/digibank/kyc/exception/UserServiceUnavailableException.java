package com.digibank.kyc.exception;

/**
 * Exception levée lorsque USER-SERVICE est indisponible (timeout, erreur réseau ou circuit ouvert).
 */
public class UserServiceUnavailableException extends RuntimeException {

    public UserServiceUnavailableException(String message) {
        super(message);
    }
}
