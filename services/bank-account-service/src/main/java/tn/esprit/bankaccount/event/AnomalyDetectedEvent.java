package tn.esprit.bankaccount.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: AI Banking Assistant -> Bank Account (signalement). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AnomalyDetectedEvent(Long accountId, String severity, String description) {
}
