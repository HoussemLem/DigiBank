package com.digibank.kyc.dto;

import com.digibank.kyc.model.DocumentType;

import java.time.LocalDateTime;

/**
 * Représentation DTO d'un document justificatif KYC exposé par l'API.
 */
public record KycDocumentResponse(
        DocumentType type,
        String fileName,
        String storagePath,
        LocalDateTime uploadedAt
) {
}
