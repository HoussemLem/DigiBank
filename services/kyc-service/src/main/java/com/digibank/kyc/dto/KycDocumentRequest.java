package com.digibank.kyc.dto;

import com.digibank.kyc.model.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Requête d'ajout d'un document justificatif à une demande KYC.
 */
public record KycDocumentRequest(
        @NotNull(message = "Le type de document est obligatoire")
        DocumentType type,

        @NotBlank(message = "Le nom du fichier est obligatoire")
        String fileName,

        @NotBlank(message = "Le chemin de stockage est obligatoire")
        String storagePath
) {
}
