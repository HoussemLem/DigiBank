package com.digibank.kyc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Document justificatif imbriqué dans une demande KYC.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KycDocument {

    /** Nature du document fourni (CIN, passeport, etc.). */
    private DocumentType type;

    /** Nom original du fichier téléversé. */
    private String fileName;

    /** Chemin de stockage du fichier sur le système ou le stockage objet. */
    private String storagePath;

    /** Date et heure d'ajout du document. */
    private LocalDateTime uploadedAt;
}
