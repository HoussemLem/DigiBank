package com.digibank.notification.exception;

public class BusinessValidationException extends RuntimeException {

    private final String errorCode;

    public BusinessValidationException(String message) {
        super(message);
        this.errorCode = "BUSINESS_RULE_VIOLATION";
    }

    public BusinessValidationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
