package com.digibank.kyc.controller;

import com.digibank.kyc.dto.KycCreateRequest;
import com.digibank.kyc.dto.KycDocumentRequest;
import com.digibank.kyc.dto.KycRejectRequest;
import com.digibank.kyc.dto.KycResponse;
import com.digibank.kyc.dto.KycStatusResponse;
import com.digibank.kyc.model.KycStatus;
import com.digibank.kyc.service.KycService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Contrôleur REST exposant les endpoints de vérification d'identité KYC.
 */
@RestController
@RequestMapping("/api/kyc")
@RequiredArgsConstructor
@Tag(name = "KYC & Verification", description = "Gestion des demandes de vérification d'identité des clients")
public class KycController {

    private final KycService kycService;

    /**
     * Crée une nouvelle demande KYC pour un client.
     */
    @PostMapping("/requests")
    @Operation(summary = "Créer une demande KYC", description = "Initialise une demande KYC au statut PENDING pour un utilisateur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Demande KYC créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Données de requête invalides"),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable dans USER-SERVICE"),
            @ApiResponse(responseCode = "409", description = "Une demande KYC existe déjà pour cet utilisateur"),
            @ApiResponse(responseCode = "503", description = "Service USER-SERVICE temporairement indisponible")
    })
    public ResponseEntity<KycResponse> create(@Valid @RequestBody KycCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kycService.create(request));
    }

    /**
     * Liste toutes les demandes KYC avec filtrage optionnel par statut.
     */
    @GetMapping("/requests")
    @Operation(summary = "Lister les demandes KYC", description = "Retourne toutes les demandes KYC ou uniquement celles correspondant au statut fourni.")
    @ApiResponse(responseCode = "200", description = "Liste des demandes récupérée avec succès")
    public ResponseEntity<List<KycResponse>> findAll(
            @RequestParam(required = false) KycStatus status) {
        return ResponseEntity.ok(kycService.findAll(status));
    }

    /**
     * Récupère le détail d'une demande KYC par son identifiant.
     */
    @GetMapping("/requests/{id}")
    @Operation(summary = "Consulter une demande KYC par ID", description = "Retourne les détails complets d'une demande KYC.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Demande KYC trouvée"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable")
    })
    public ResponseEntity<KycResponse> findById(@PathVariable String id) {
        return ResponseEntity.ok(kycService.findById(id));
    }

    /**
     * Récupère uniquement le statut KYC d'un client donné.
     */
    @GetMapping("/users/{userId}/status")
    @Operation(summary = "Consulter le statut KYC d'un utilisateur", description = "Renvoie l'identifiant utilisateur et son statut KYC actuel.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut KYC récupéré"),
            @ApiResponse(responseCode = "404", description = "Aucune demande KYC trouvée pour cet utilisateur")
    })
    public ResponseEntity<KycStatusResponse> getStatusByUserId(@PathVariable String userId) {
        KycResponse kyc = kycService.findByUserId(userId);
        return ResponseEntity.ok(new KycStatusResponse(kyc.userId(), kyc.status()));
    }

    /**
     * Ajoute un document justificatif à une demande KYC au statut PENDING.
     */
    @PostMapping("/requests/{id}/documents")
    @Operation(summary = "Ajouter un document à une demande KYC", description = "Ajoute une pièce justificative lorsque la demande est encore au statut PENDING.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document ajouté avec succès"),
            @ApiResponse(responseCode = "400", description = "Données du document invalides"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable"),
            @ApiResponse(responseCode = "409", description = "Ajout impossible dans le statut actuel de la demande")
    })
    public ResponseEntity<KycResponse> addDocument(
            @PathVariable String id,
            @Valid @RequestBody KycDocumentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kycService.addDocument(id, request));
    }

    /**
     * Soumet une demande KYC pour analyse (PENDING -> UNDER_REVIEW).
     */
    @PutMapping("/requests/{id}/submit")
    @Operation(summary = "Soumettre une demande KYC pour vérification", description = "Passe la demande de PENDING à UNDER_REVIEW si au moins un document est fourni.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Demande soumise pour vérification"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition non autorisée ou aucun document attaché")
    })
    public ResponseEntity<KycResponse> submitForReview(@PathVariable String id) {
        return ResponseEntity.ok(kycService.submitForReview(id));
    }

    /**
     * Valide une demande KYC en cours d'analyse (UNDER_REVIEW -> VERIFIED).
     */
    @PutMapping("/requests/{id}/approve")
    @Operation(summary = "Approuver une demande KYC", description = "Passe la demande de UNDER_REVIEW à VERIFIED.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Demande KYC approuvée"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition non autorisée dans le statut actuel")
    })
    public ResponseEntity<KycResponse> approve(
            @PathVariable String id,
            @RequestParam(defaultValue = "agent-1") String reviewerId) {
        return ResponseEntity.ok(kycService.approve(id, reviewerId));
    }

    /**
     * Rejette une demande KYC en cours d'analyse (UNDER_REVIEW -> REJECTED).
     */
    @PutMapping("/requests/{id}/reject")
    @Operation(summary = "Rejeter une demande KYC", description = "Passe la demande de UNDER_REVIEW à REJECTED avec un motif obligatoire.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Demande KYC rejetée"),
            @ApiResponse(responseCode = "400", description = "Motif de rejet invalide ou manquant"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition non autorisée dans le statut actuel")
    })
    public ResponseEntity<KycResponse> reject(
            @PathVariable String id,
            @RequestParam(defaultValue = "agent-1") String reviewerId,
            @Valid @RequestBody KycRejectRequest request) {
        return ResponseEntity.ok(kycService.reject(id, reviewerId, request.reason()));
    }

    /**
     * Supprime une demande KYC existante.
     */
    @DeleteMapping("/requests/{id}")
    @Operation(summary = "Supprimer une demande KYC", description = "Supprime définitivement une demande KYC.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Demande KYC supprimée"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable")
    })
    public ResponseEntity<Void> delete(@PathVariable String id) {
        kycService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
