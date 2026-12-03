package tn.esprit.bankaccount.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Consumed: KYC &amp; Verification -> Bank Account. Field names must be aligned with the KYC team. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KycVerifiedEvent(Long userId, String status) {
}
