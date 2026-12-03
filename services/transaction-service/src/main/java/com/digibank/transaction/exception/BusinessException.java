package com.digibank.transaction.exception;

/** A business rule prevents the action (e.g. editing a COMPLETED transfer). */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
