package com.digibank.kyc.controller;

import com.digibank.kyc.dto.KycCreateRequest;
import com.digibank.kyc.dto.KycDocumentRequest;
import com.digibank.kyc.dto.KycRejectRequest;
import com.digibank.kyc.dto.KycResponse;
import com.digibank.kyc.dto.KycStatusResponse;
import com.digibank.kyc.model.DocumentType;
import com.digibank.kyc.model.KycStatus;
import com.digibank.kyc.service.KycDocumentStorageService;
import com.digibank.kyc.service.KycService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.MediaTypeFactory;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Contrôleur REST exposant les endpoints de vérification d'identité KYC.
 */
@RestController
@Slf4j
@RequestMapping("/api/kyc")
@RequiredArgsConstructor
@Tag(name = "KYC & Verification", description = "Gestion des demandes de vérification d'identité des clients")
public class KycController {

    private final KycService kycService;
    private final KycDocumentStorageService documentStorage;

    /**
     * Crée une nouvelle demande KYC pour un client.
     */
    @PostMapping("/requests")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Créer une demande KYC", description = "Initialise une demande KYC au statut PENDING pour un utilisateur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Demande KYC créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Données de requête invalides"),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable dans USER-SERVICE"),
            @ApiResponse(responseCode = "409", description = "Une demande KYC existe déjà pour cet utilisateur"),
            @ApiResponse(responseCode = "503", description = "Service USER-SERVICE temporairement indisponible")
    })
    public ResponseEntity<KycResponse> create(@Valid @RequestBody KycCreateRequest request,
                                              Authentication authentication) {
        if (!request.userId().equals(authentication.getName())) {
            throw new AccessDeniedException("A client can only open their own KYC request.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(kycService.createAuthenticated(request));
    }

    /**
     * Liste toutes les demandes KYC avec filtrage optionnel par statut.
     */
    @GetMapping("/requests")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    @Operation(summary = "Lister les demandes KYC", description = "Retourne toutes les demandes KYC ou uniquement celles correspondant au statut fourni.")
    @ApiResponse(responseCode = "200", description = "Liste des demandes récupérée avec succès")
    public ResponseEntity<List<KycResponse>> findAll(
            @RequestParam(required = false) KycStatus status) {
        return ResponseEntity.ok(kycService.findAll(status));
    }

    /** Returns only the authenticated client's KYC case. */
    @GetMapping("/requests/my")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Consulter mon dossier KYC")
    public ResponseEntity<KycResponse> findMine(Authentication authentication) {
        return ResponseEntity.ok(kycService.findByUserId(authentication.getName()));
    }

    /**
     * Récupère le détail d'une demande KYC par son identifiant.
     */
    @GetMapping("/requests/{id}")
    @PreAuthorize("hasRole('CLIENT') or hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    @Operation(summary = "Consulter une demande KYC par ID", description = "Retourne les détails complets d'une demande KYC.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Demande KYC trouvée"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable")
    })
    public ResponseEntity<KycResponse> findById(@PathVariable String id, Authentication authentication) {
        KycResponse request = kycService.findById(id);
        assertOwnerOrStaff(request.userId(), authentication);
        return ResponseEntity.ok(request);
    }

    /**
     * Récupère uniquement le statut KYC d'un client donné.
     */
    @GetMapping("/users/{userId}/status")
    @PreAuthorize("hasRole('CLIENT') or hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    @Operation(summary = "Consulter le statut KYC d'un utilisateur", description = "Renvoie l'identifiant utilisateur et son statut KYC actuel.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut KYC récupéré"),
            @ApiResponse(responseCode = "404", description = "Aucune demande KYC trouvée pour cet utilisateur")
    })
    public ResponseEntity<KycStatusResponse> getStatusByUserId(@PathVariable String userId, Authentication authentication) {
        assertOwnerOrStaff(userId, authentication);
        KycResponse kyc = kycService.findByUserId(userId);
        return ResponseEntity.ok(new KycStatusResponse(kyc.userId(), kyc.status()));
    }

    /**
     * Ajoute un document justificatif à une demande KYC au statut PENDING.
     */
    @PostMapping("/requests/{id}/documents")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Ajouter un document à une demande KYC", description = "Ajoute une pièce justificative lorsque la demande est encore au statut PENDING.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document ajouté avec succès"),
            @ApiResponse(responseCode = "400", description = "Données du document invalides"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable"),
            @ApiResponse(responseCode = "409", description = "Ajout impossible dans le statut actuel de la demande")
    })
    public ResponseEntity<KycResponse> addDocument(
            @PathVariable String id,
            @Valid @RequestBody KycDocumentRequest request,
            Authentication authentication) {
        assertOwnRequest(id, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(kycService.addDocument(id, request));
    }

    /** Stores the actual uploaded PDF/image, then attaches its private storage key to the case. */
    @PostMapping(value = "/requests/{id}/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Téléverser une pièce justificative KYC")
    public ResponseEntity<KycResponse> uploadDocument(
            @PathVariable String id,
            @RequestParam DocumentType type,
            @RequestPart("file") MultipartFile file,
            Authentication authentication) throws java.io.IOException {
        assertOwnRequest(id, authentication);
        String previousPath = kycService.findById(id).documents().stream()
                .filter(document -> document.type() == type)
                .map(com.digibank.kyc.dto.KycDocumentResponse::storagePath)
                .filter(path -> path != null && !path.isBlank())
                .findFirst().orElse(null);
        KycDocumentStorageService.StoredDocument stored = documentStorage.store(id, file);
        try {
            KycDocumentRequest document = new KycDocumentRequest(type, stored.fileName(), stored.storagePath());
            KycResponse response = kycService.addDocument(id, document);
            if (previousPath != null && !previousPath.equals(stored.storagePath())) {
                try { documentStorage.delete(previousPath); }
                catch (java.io.IOException cleanupError) { log.warn("Could not remove replaced KYC document {}: {}", previousPath, cleanupError.getMessage()); }
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException error) {
            try {
                documentStorage.delete(stored.storagePath());
            } catch (java.io.IOException cleanupError) {
                error.addSuppressed(cleanupError);
            }
            throw error;
        }
    }

    /** Downloads a submitted document only for its owner or authorized bank staff. */
    @GetMapping("/requests/{id}/documents/{documentIndex}/download")
    @PreAuthorize("hasRole('CLIENT') or hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    @Operation(summary = "Télécharger une pièce justificative KYC")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable String id,
            @PathVariable int documentIndex,
            Authentication authentication) throws java.io.IOException {
        KycResponse request = kycService.findById(id);
        assertOwnerOrStaff(request.userId(), authentication);
        if (documentIndex < 0 || documentIndex >= request.documents().size()) {
            return ResponseEntity.notFound().build();
        }
        var document = request.documents().get(documentIndex);
        if (document.storagePath() == null || document.storagePath().isBlank()) {
            return ResponseEntity.notFound().build();
        }
        var file = documentStorage.resolve(document.storagePath());
        if (!java.nio.file.Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(document.fileName(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(resource);
    }

    /**
     * Soumet une demande KYC pour analyse (PENDING -> UNDER_REVIEW).
     */
    @PutMapping("/requests/{id}/submit")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Soumettre une demande KYC pour vérification", description = "Passe la demande de PENDING à UNDER_REVIEW si au moins un document est fourni.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Demande soumise pour vérification"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition non autorisée ou aucun document attaché")
    })
    public ResponseEntity<KycResponse> submitForReview(@PathVariable String id, Authentication authentication) {
        assertOwnRequest(id, authentication);
        return ResponseEntity.ok(kycService.submitForReview(id));
    }

    /** Agent starts review after the client has provided documents through the bank's secure channel. */
    @PutMapping("/requests/{id}/review")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    @Operation(summary = "Démarrer la vérification après réception des documents")
    public ResponseEntity<KycResponse> startAgentReview(@PathVariable String id) {
        return ResponseEntity.ok(kycService.startAgentReview(id));
    }

    /**
     * Valide une demande KYC en cours d'analyse (UNDER_REVIEW -> VERIFIED).
     */
    @PutMapping("/requests/{id}/approve")
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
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
    @PreAuthorize("hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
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
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @Operation(summary = "Supprimer une demande KYC", description = "Supprime définitivement une demande KYC.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Demande KYC supprimée"),
            @ApiResponse(responseCode = "404", description = "Demande KYC introuvable")
    })
    public ResponseEntity<Void> delete(@PathVariable String id) {
        kycService.delete(id);
        try {
            documentStorage.deleteRequest(id);
        } catch (java.io.IOException error) {
            throw new IllegalStateException("KYC files could not be removed from storage.", error);
        }
        return ResponseEntity.noContent().build();
    }

    private void assertOwnRequest(String requestId, Authentication authentication) {
        KycResponse request = kycService.findById(requestId);
        if (!request.userId().equals(authentication.getName())) {
            throw new AccessDeniedException("You can only update your own KYC request.");
        }
    }

    private void assertOwnerOrStaff(String userId, Authentication authentication) {
        boolean staff = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_BANK_AGENT")
                        || authority.getAuthority().equals("ROLE_ADMINISTRATOR"));
        if (!staff && !userId.equals(authentication.getName())) {
            throw new AccessDeniedException("You can only view your own KYC information.");
        }
    }
}
