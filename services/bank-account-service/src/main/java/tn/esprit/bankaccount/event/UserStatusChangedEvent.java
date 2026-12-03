package tn.esprit.bankaccount.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: User Service -> Bank Account. newStatus e.g. ACTIVE, SUSPENDED, BLOCKED, DISABLED. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserStatusChangedEvent(String userId, String newStatus) {
}
