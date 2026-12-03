package com.digibank.kyc.config;

import com.digibank.kyc.model.DocumentType;
import com.digibank.kyc.model.KycDocument;
import com.digibank.kyc.model.KycRequest;
import com.digibank.kyc.model.KycStatus;
import com.digibank.kyc.repository.KycRequestRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Configuration d'initialisation de données de démonstration dans MongoDB au démarrage.
 */
@Slf4j
@Configuration
public class KycDataConfig {

    /**
     * Insère 5 demandes KYC initiales si la collection {@code kyc_requests} est vide.
     */
    @Bean
    CommandLineRunner initKycData(KycRequestRepository kycRequestRepository) {
        return args -> {
            if (kycRequestRepository.count() > 0) {
                log.info("Collection kyc_requests déjà peuplée, aucune donnée de test insérée.");
                return;
            }

            LocalDateTime now = LocalDateTime.now();

            // 1. user-1 : PENDING avec un document CIN
            KycRequest user1 = KycRequest.builder()
                    .userId("user-1")
                    .status(KycStatus.PENDING)
                    .documents(List.of(
                            KycDocument.builder()
                                    .type(DocumentType.CIN)
                                    .fileName("cin_user1_recto_verso.pdf")
                                    .storagePath("/uploads/kyc/user-1/cin_user1_recto_verso.pdf")
                                    .uploadedAt(now.minusHours(5))
                                    .build()
                    ))
                    .build();

            // 2. user-2 : PENDING sans document
            KycRequest user2 = KycRequest.builder()
                    .userId("user-2")
                    .status(KycStatus.PENDING)
                    .documents(List.of())
                    .build();

            // 3. user-3 : UNDER_REVIEW (soumis avec pièces justificatives)
            KycRequest user3 = KycRequest.builder()
                    .userId("user-3")
                    .status(KycStatus.UNDER_REVIEW)
                    .documents(List.of(
                            KycDocument.builder()
                                    .type(DocumentType.CIN)
                                    .fileName("cin_user3.jpg")
                                    .storagePath("/uploads/kyc/user-3/cin_user3.jpg")
                                    .uploadedAt(now.minusDays(2))
                                    .build(),
                            KycDocument.builder()
                                    .type(DocumentType.SELFIE)
                                    .fileName("selfie_user3.jpg")
                                    .storagePath("/uploads/kyc/user-3/selfie_user3.jpg")
                                    .uploadedAt(now.minusDays(2).plusMinutes(5))
                                    .build()
                    ))
                    .submittedAt(now.minusDays(2).plusMinutes(15))
                    .build();

            // 4. user-4 : VERIFIED
            KycRequest user4 = KycRequest.builder()
                    .userId("user-4")
                    .status(KycStatus.VERIFIED)
                    .documents(List.of(
                            KycDocument.builder()
                                    .type(DocumentType.PASSPORT)
                                    .fileName("passeport_user4.pdf")
                                    .storagePath("/uploads/kyc/user-4/passeport_user4.pdf")
                                    .uploadedAt(now.minusDays(7))
                                    .build(),
                            KycDocument.builder()
                                    .type(DocumentType.PROOF_OF_ADDRESS)
                                    .fileName("facture_electricite_user4.pdf")
                                    .storagePath("/uploads/kyc/user-4/facture_electricite_user4.pdf")
                                    .uploadedAt(now.minusDays(7).plusMinutes(4))
                                    .build(),
                            KycDocument.builder()
                                    .type(DocumentType.SELFIE)
                                    .fileName("selfie_user4.png")
                                    .storagePath("/uploads/kyc/user-4/selfie_user4.png")
                                    .uploadedAt(now.minusDays(7).plusMinutes(8))
                                    .build()
                    ))
                    .submittedAt(now.minusDays(7).plusMinutes(12))
                    .reviewedAt(now.minusDays(5))
                    .reviewerId("agent-1")
                    .build();

            // 5. user-5 : REJECTED avec un motif de rejet
            KycRequest user5 = KycRequest.builder()
                    .userId("user-5")
                    .status(KycStatus.REJECTED)
                    .documents(List.of(
                            KycDocument.builder()
                                    .type(DocumentType.CIN)
                                    .fileName("cin_user5_flou.jpg")
                                    .storagePath("/uploads/kyc/user-5/cin_user5_flou.jpg")
                                    .uploadedAt(now.minusDays(4))
                                    .build()
                    ))
                    .submittedAt(now.minusDays(4).plusMinutes(10))
                    .reviewedAt(now.minusDays(3))
                    .reviewerId("agent-2")
                    .rejectionReason("Document d'identité expiré et photographie illisible")
                    .build();

            kycRequestRepository.saveAll(List.of(user1, user2, user3, user4, user5));
            log.info("5 demandes KYC de démonstration insérées dans MongoDB.");
        };
    }
}
