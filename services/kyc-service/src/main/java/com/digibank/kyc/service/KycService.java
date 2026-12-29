package com.digibank.kyc.service;

import com.digibank.kyc.client.UserClient;
import com.digibank.kyc.client.UserSummaryResponse;
import com.digibank.kyc.dto.KycCreateRequest;
import com.digibank.kyc.dto.KycDocumentRequest;
import com.digibank.kyc.dto.KycMapper;
import com.digibank.kyc.dto.KycResponse;
import com.digibank.kyc.exception.DuplicateKycException;
import com.digibank.kyc.exception.InvalidKycStateException;
import com.digibank.kyc.exception.KycNotFoundException;
import com.digibank.kyc.exception.UserServiceUnavailableException;
import com.digibank.kyc.model.KycDocument;
import com.digibank.kyc.model.KycRequest;
import com.digibank.kyc.model.KycStatus;
import com.digibank.kyc.repository.KycRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service métier gérant le cycle de vie des demandes de vérification KYC.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KycService {

    private final KycRequestRepository kycRequestRepository;
    private final UserClient userClient;

    @Autowired(required = false)
    private KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * Crée une nouvelle demande KYC à l'état PENDING pour un utilisateur,
     * après vérification de son existence auprès de USER-SERVICE.
     *
     * @param request données de création contenant l'identifiant client
     * @return la demande KYC créée
     */
    public KycResponse create(KycCreateRequest request) {
        // Keep the explicit user-service check for internal callers that use this method.
        UserSummaryResponse user = userClient.getUserById(request.userId());
        if (user == null || user.fallback()) {
            throw new UserServiceUnavailableException(
                    "USER-SERVICE est temporairement indisponible, impossible de vérifier l'utilisateur : "
                            + request.userId());
        }
        return saveRequest(request);
    }

    /**
     * For a request already authenticated and owner-checked by KycController, the signed JWT
     * is the identity proof. Avoid making case creation depend on a second service call.
     */
    public KycResponse createAuthenticated(KycCreateRequest request) {
        return saveRequest(request);
    }

    private KycResponse saveRequest(KycCreateRequest request) {
        if (kycRequestRepository.findByUserId(request.userId()).isPresent()) {
            throw new DuplicateKycException(
                    "Une demande KYC existe déjà pour l'utilisateur : " + request.userId());
        }

        KycRequest kycRequest = KycRequest.builder()
                .userId(request.userId())
                .status(KycStatus.PENDING)
                .documents(new ArrayList<>())
                .build();

        return KycMapper.toResponse(kycRequestRepository.save(kycRequest));
    }

    /**
     * Liste les demandes KYC, éventuellement filtrées par statut.
     *
     * @param status statut optionnel pour filtrer les résultats
     * @return la liste des demandes correspondantes
     */
    public List<KycResponse> findAll(KycStatus status) {
        List<KycRequest> requests = (status == null)
                ? kycRequestRepository.findAll()
                : kycRequestRepository.findByStatus(status);

        return requests.stream()
                .map(KycMapper::toResponse)
                .toList();
    }

    /**
     * Récupère une demande KYC par son identifiant technique.
     *
     * @param id identifiant de la demande
     * @return la demande correspondante
     */
    public KycResponse findById(String id) {
        return KycMapper.toResponse(getEntityById(id));
    }

    /**
     * Récupère la demande KYC associée à un utilisateur.
     *
     * @param userId identifiant du client
     * @return la demande correspondante
     */
    public KycResponse findByUserId(String userId) {
        KycRequest kycRequest = kycRequestRepository.findByUserId(userId)
                .orElseThrow(() -> new KycNotFoundException(
                        "Demande KYC introuvable pour l'utilisateur : " + userId));
        return KycMapper.toResponse(kycRequest);
    }

    /**
     * Ajoute un document justificatif à une demande en attente ou rejetée.
     *
     * @param id      identifiant de la demande
     * @param request informations du document à attacher
     * @return la demande mise à jour
     */
    public KycResponse addDocument(String id, KycDocumentRequest request) {
        KycRequest kycRequest = getEntityById(id);
        if (kycRequest.getStatus() != KycStatus.PENDING && kycRequest.getStatus() != KycStatus.REJECTED) {
            throw new InvalidKycStateException(
                    "Impossible d'ajouter un document lorsque la demande est au statut " + kycRequest.getStatus());
        }

        if (kycRequest.getDocuments() == null) {
            kycRequest.setDocuments(new ArrayList<>());
        }

        KycDocument document = KycDocument.builder()
                .type(request.type())
                .fileName(request.fileName())
                .storagePath(request.storagePath())
                .uploadedAt(LocalDateTime.now())
                .build();

        // A re-upload of the same document type replaces the previous version instead of
        // leaving several files that look equally current to the reviewer.
        kycRequest.getDocuments().removeIf(existing -> existing.getType() == request.type());
        kycRequest.getDocuments().add(document);
        return KycMapper.toResponse(kycRequestRepository.save(kycRequest));
    }

    /**
     * Soumet ou resoumet une demande KYC pour vérification (PENDING/REJECTED -> UNDER_REVIEW).
     * Nécessite au moins un document attaché.
     *
     * @param id identifiant de la demande
     * @return la demande mise à jour
     */
    public KycResponse submitForReview(String id) {
        KycRequest kycRequest = getEntityById(id);
        if (kycRequest.getStatus() != KycStatus.PENDING && kycRequest.getStatus() != KycStatus.REJECTED) {
            throw new InvalidKycStateException(
                    "Impossible de soumettre la demande pour vérification lorsqu'elle est au statut "
                            + kycRequest.getStatus());
        }

        boolean hasIdentityDocument = kycRequest.getDocuments() != null && kycRequest.getDocuments().stream()
                .anyMatch(document -> document.getType() == com.digibank.kyc.model.DocumentType.CIN
                        || document.getType() == com.digibank.kyc.model.DocumentType.PASSPORT);
        boolean hasProofOfAddress = kycRequest.getDocuments() != null && kycRequest.getDocuments().stream()
                .anyMatch(document -> document.getType() == com.digibank.kyc.model.DocumentType.PROOF_OF_ADDRESS);
        if (!hasIdentityDocument || !hasProofOfAddress) {
            List<String> missing = new ArrayList<>();
            if (!hasIdentityDocument) missing.add("a national ID card or passport");
            if (!hasProofOfAddress) missing.add("proof of address");
            throw new InvalidKycStateException("KYC submission is missing: " + String.join(" and ", missing) + ".");
        }

        kycRequest.setStatus(KycStatus.UNDER_REVIEW);
        kycRequest.setSubmittedAt(LocalDateTime.now());
        kycRequest.setRejectionReason(null);

        return KycMapper.toResponse(kycRequestRepository.save(kycRequest));
    }

    /** Agent confirms documents were received through the bank's secure channel. */
    public KycResponse startAgentReview(String id) {
        KycRequest kycRequest = getEntityById(id);
        assertStatus(kycRequest, KycStatus.PENDING, "démarrer la vérification après réception des documents");
        kycRequest.setStatus(KycStatus.UNDER_REVIEW);
        kycRequest.setSubmittedAt(LocalDateTime.now());
        return KycMapper.toResponse(kycRequestRepository.save(kycRequest));
    }

    /**
     * Approuve une demande KYC en cours d'analyse (UNDER_REVIEW -> VERIFIED).
     *
     * @param id         identifiant de la demande
     * @param reviewerId identifiant du vérificateur
     * @return la demande validée
     */
    public KycResponse approve(String id, String reviewerId) {
        KycRequest kycRequest = getEntityById(id);
        assertStatus(kycRequest, KycStatus.UNDER_REVIEW, "approuver la demande");

        kycRequest.setStatus(KycStatus.VERIFIED);
        kycRequest.setReviewedAt(LocalDateTime.now());
        kycRequest.setReviewerId(reviewerId);
        kycRequest.setRejectionReason(null);

        KycRequest saved = kycRequestRepository.save(kycRequest);

        publishKycEvent("kyc-verified", saved.getUserId(), Map.of(
                "eventId", UUID.randomUUID().toString(),
                "userId", saved.getUserId(),
                "status", saved.getStatus().name(),
                "verifiedAt", saved.getReviewedAt()
        ));
        publishKycEvent("notification-requests", saved.getUserId(), Map.of(
                "eventId", "kyc-verified-" + saved.getId(),
                "userId", saved.getUserId(),
                "type", "KYC",
                "priority", "HIGH",
                "sourceService", "kyc-service",
                "title", "Identité vérifiée",
                "message", "Votre dossier KYC a été vérifié avec succès."
        ));

        return KycMapper.toResponse(saved);
    }

    /**
     * Rejette une demande KYC en cours d'analyse (UNDER_REVIEW -> REJECTED).
     *
     * @param id         identifiant de la demande
     * @param reviewerId identifiant du vérificateur
     * @param reason     motif du rejet
     * @return la demande rejetée
     */
    public KycResponse reject(String id, String reviewerId, String reason) {
        KycRequest kycRequest = getEntityById(id);
        assertStatus(kycRequest, KycStatus.UNDER_REVIEW, "rejeter la demande");

        kycRequest.setStatus(KycStatus.REJECTED);
        kycRequest.setReviewedAt(LocalDateTime.now());
        kycRequest.setReviewerId(reviewerId);
        kycRequest.setRejectionReason(reason);

        KycRequest saved = kycRequestRepository.save(kycRequest);

        publishKycEvent("notification-requests", saved.getUserId(), Map.of(
                "eventId", "kyc-rejected-" + saved.getId(),
                "userId", saved.getUserId(),
                "type", "KYC",
                "priority", "HIGH",
                "sourceService", "kyc-service",
                "title", "Dossier KYC rejeté",
                "message", "Votre dossier KYC a été rejeté : " + reason
        ));

        return KycMapper.toResponse(saved);
    }

    private void publishKycEvent(String topic, String key, Map<String, Object> payload) {
        if (kafkaTemplate == null) {
            return;
        }
        try {
            kafkaTemplate.send(topic, key, payload);
        } catch (Exception e) {
            log.warn("Impossible de publier l'événement Kafka sur {} : {}", topic, e.getMessage());
        }
    }

    /**
     * Supprime une demande KYC existante.
     *
     * @param id identifiant de la demande à supprimer
     */
    public void delete(String id) {
        KycRequest kycRequest = getEntityById(id);
        kycRequestRepository.delete(kycRequest);
    }

    private KycRequest getEntityById(String id) {
        return kycRequestRepository.findById(id)
                .orElseThrow(() -> new KycNotFoundException(
                        "Demande KYC introuvable avec l'id : " + id));
    }

    private void assertStatus(KycRequest kycRequest, KycStatus expectedStatus, String action) {
        if (kycRequest.getStatus() != expectedStatus) {
            throw new InvalidKycStateException(String.format(
                    "Impossible de %s : statut attendu %s, mais statut actuel %s",
                    action, expectedStatus, kycRequest.getStatus()));
        }
    }
}
