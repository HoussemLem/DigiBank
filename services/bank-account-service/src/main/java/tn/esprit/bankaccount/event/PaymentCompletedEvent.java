package tn.esprit.bankaccount.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: Card &amp; Payment -> Bank Account. The reference is the one used to reserve the funds. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentCompletedEvent(String reference) {
}
