package com.digibank.kyc.model;

/**
 * Statuts possibles d'une demande de vérification KYC.
 */
public enum KycStatus {
    /** Demande soumise en attente de prise en charge. */
    PENDING,
    /** Demande en cours d'analyse par un vérificateur. */
    UNDER_REVIEW,
    /** Identité du client validée. */
    VERIFIED,
    /** Demande refusée avec un motif de rejet. */
    REJECTED
}
