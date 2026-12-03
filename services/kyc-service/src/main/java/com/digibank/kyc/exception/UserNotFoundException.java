package com.digibank.kyc.exception;

/**
 * Exception levée lorsque l'utilisateur référencé n'existe pas dans USER-SERVICE.
 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super(message);
    }
}
