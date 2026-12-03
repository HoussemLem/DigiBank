package tn.esprit.bankaccount.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: KYC &amp; Verification -> Bank Account. Accepts numeric or string userId values. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KycVerifiedEvent(String userId, String status) {
}
