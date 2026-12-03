package com.digibank.notification.sender;

public class DeliveryException extends RuntimeException {

    private final boolean retryable;

    public DeliveryException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public static DeliveryException permanent(String message) {
        return new DeliveryException(message, false);
    }

    public static DeliveryException temporary(String message) {
        return new DeliveryException(message, true);
    }

    public boolean isRetryable() {
        return retryable;
    }
}
