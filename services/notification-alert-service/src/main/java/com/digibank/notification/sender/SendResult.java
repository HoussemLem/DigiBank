package com.digibank.notification.sender;

/**
 * @param providerMessageId id returned by the provider, kept for tracking
 * @param delivered         true when the provider confirms reception immediately (in-app);
 *                          false when it only accepted the message (SENT, receipt comes later)
 */
public record SendResult(String providerMessageId, boolean delivered) {

    public static SendResult sent(String providerMessageId) {
        return new SendResult(providerMessageId, false);
    }

    public static SendResult delivered(String providerMessageId) {
        return new SendResult(providerMessageId, true);
    }
}
