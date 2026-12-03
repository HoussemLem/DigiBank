package com.digibank.kyc.dto;

import com.digibank.kyc.model.KycStatus;

/**
 * DTO minimaliste retournant le statut KYC d'un utilisateur.
 */
public record KycStatusResponse(
        String userId,
        KycStatus status
) {
}
