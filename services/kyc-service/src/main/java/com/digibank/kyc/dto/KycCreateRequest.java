package com.digibank.kyc.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Requête de création d'une demande KYC pour un client.
 */
public record KycCreateRequest(
        @NotBlank(message = "L'identifiant utilisateur est obligatoire")
        String userId
) {
}
