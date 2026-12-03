package com.digibank.kyc.dto;

import com.digibank.kyc.model.KycStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Représentation DTO complète d'une demande KYC exposée par l'API.
 */
public record KycResponse(
        String id,
        String userId,
        KycStatus status,
        List<KycDocumentResponse> documents,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt,
        String reviewerId,
        String rejectionReason
) {
}
