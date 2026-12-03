package com.digibank.transaction.exception;

public class BankAccountUnavailableException extends RuntimeException {
    public BankAccountUnavailableException(String message) {
        super(message);
    }
}
