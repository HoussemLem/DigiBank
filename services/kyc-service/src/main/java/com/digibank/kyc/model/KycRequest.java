package com.digibank.kyc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Document MongoDB représentant la demande de vérification KYC d'un client.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "kyc_requests")
public class KycRequest {

    /** Identifiant technique unique généré par MongoDB. */
    @Id
    private String id;

    /** Identifiant unique du client (un seul dossier KYC actif par utilisateur). */
    @Indexed(unique = true)
    private String userId;

    /** Statut actuel de la vérification (PENDING par défaut à la création). */
    @Builder.Default
    private KycStatus status = KycStatus.PENDING;

    /** Liste des documents justificatifs associés à la demande. */
    @Builder.Default
    private List<KycDocument> documents = new ArrayList<>();

    /** Date et heure de soumission de la demande. */
    private LocalDateTime submittedAt;

    /** Date et heure de la décision (validation ou rejet). */
    private LocalDateTime reviewedAt;

    /** Identifiant du vérificateur ayant traité le dossier. */
    private String reviewerId;

    /** Motif détaillé en cas de rejet de la demande. */
    private String rejectionReason;
}
