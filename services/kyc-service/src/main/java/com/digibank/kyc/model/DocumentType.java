package com.digibank.kyc.model;

/**
 * Types de pièces justificatives acceptées lors d'une procédure KYC.
 */
public enum DocumentType {
    /** Carte d'Identité Nationale. */
    CIN,
    /** Passeport. */
    PASSPORT,
    /** Justificatif de domicile. */
    PROOF_OF_ADDRESS,
    /** Photo selfie pour vérification biométrique/visuelle. */
    SELFIE
}
