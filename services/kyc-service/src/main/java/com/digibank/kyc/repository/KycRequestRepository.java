package com.digibank.kyc.repository;

import com.digibank.kyc.model.KycRequest;
import com.digibank.kyc.model.KycStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data MongoDB pour l'accès aux demandes KYC.
 */
@Repository
public interface KycRequestRepository extends MongoRepository<KycRequest, String> {

    /**
     * Récupère toutes les demandes KYC correspondant à un statut donné.
     *
     * @param status le statut recherché
     * @return la liste des demandes correspondantes
     */
    List<KycRequest> findByStatus(KycStatus status);

    /**
     * Recherche la demande KYC associée à un utilisateur donné.
     *
     * @param userId l'identifiant du client
     * @return la demande si elle existe
     */
    Optional<KycRequest> findByUserId(String userId);
}
