package com.digibank.kyc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Requête de rejet d'une demande KYC avec justification.
 */
public record KycRejectRequest(
        @NotBlank(message = "Le motif de rejet est obligatoire")
        @Size(min = 5, message = "Le motif de rejet doit contenir au moins 5 caractères")
        String reason
) {
}
