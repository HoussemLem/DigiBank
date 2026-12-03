package com.digibank.kyc.dto;

import com.digibank.kyc.model.KycDocument;
import com.digibank.kyc.model.KycRequest;

import java.util.List;

/**
 * Utilitaire de conversion des entités MongoDB KYC vers les DTO de réponse.
 */
public final class KycMapper {

    private KycMapper() {
        // Classe utilitaire non instanciable
    }

    /**
     * Convertit une entité {@link KycRequest} en {@link KycResponse}.
     *
     * @param kycRequest l'entité à convertir
     * @return le DTO correspondant, ou {@code null} si l'entrée est nulle
     */
    public static KycResponse toResponse(KycRequest kycRequest) {
        if (kycRequest == null) {
            return null;
        }

        List<KycDocumentResponse> documentResponses = kycRequest.getDocuments() == null
                ? List.of()
                : kycRequest.getDocuments().stream()
                        .map(KycMapper::toDocumentResponse)
                        .toList();

        return new KycResponse(
                kycRequest.getId(),
                kycRequest.getUserId(),
                kycRequest.getStatus(),
                documentResponses,
                kycRequest.getSubmittedAt(),
                kycRequest.getReviewedAt(),
                kycRequest.getReviewerId(),
                kycRequest.getRejectionReason()
        );
    }

    /**
     * Convertit un document imbriqué {@link KycDocument} en {@link KycDocumentResponse}.
     *
     * @param document le document à convertir
     * @return le DTO correspondant, ou {@code null} si l'entrée est nulle
     */
    public static KycDocumentResponse toDocumentResponse(KycDocument document) {
        if (document == null) {
            return null;
        }

        return new KycDocumentResponse(
                document.getType(),
                document.getFileName(),
                document.getStoragePath(),
                document.getUploadedAt()
        );
    }
}
