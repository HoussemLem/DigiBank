package com.digibank.kyc.client;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * DTO représentant la réponse minimale de USER-SERVICE pour un utilisateur.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserSummaryResponse(
        String id,
        String username,
        String email,
        @JsonIgnore boolean fallback
) {
    /**
     * Crée un objet de repli (fallback) lorsque USER-SERVICE est indisponible.
     */
    public static UserSummaryResponse fallback(String userId) {
        return new UserSummaryResponse(userId, null, null, true);
    }
}
