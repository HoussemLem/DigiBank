package com.digibank.notification.kafka;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Converts the user id found in an event into this service's UUID user id.
 * A UUID (the Keycloak "sub") is used as is. A numeric id (loan-credit-service today) is mapped to a
 * stable name-based UUID so the event is not lost, but it will not match the Keycloak user:
 * the services still have to agree on one user id format.
 */
public final class UserIdMapper {

    private UserIdMapper() {
    }

    public static UUID toUuid(String rawUserId) {
        if (rawUserId == null || rawUserId.isBlank()) {
            return null;
        }
        String value = rawUserId.trim();
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException notAUuid) {
            return UUID.nameUUIDFromBytes(("digibank-user:" + value).getBytes(StandardCharsets.UTF_8));
        }
    }

    public static boolean isUuid(String rawUserId) {
        if (rawUserId == null) {
            return false;
        }
        try {
            UUID.fromString(rawUserId.trim());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
