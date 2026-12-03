package com.digibank.kyc.service;

import com.digibank.kyc.client.UserClient;
import com.digibank.kyc.client.UserSummaryResponse;
import com.digibank.kyc.dto.KycCreateRequest;
import com.digibank.kyc.dto.KycDocumentRequest;
import com.digibank.kyc.dto.KycResponse;
import com.digibank.kyc.exception.DuplicateKycException;
import com.digibank.kyc.exception.InvalidKycStateException;
import com.digibank.kyc.exception.UserNotFoundException;
import com.digibank.kyc.exception.UserServiceUnavailableException;
import com.digibank.kyc.model.DocumentType;
import com.digibank.kyc.model.KycDocument;
import com.digibank.kyc.model.KycRequest;
import com.digibank.kyc.model.KycStatus;
import com.digibank.kyc.repository.KycRequestRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link KycService} avec JUnit 5 et Mockito.
 */
@ExtendWith(MockitoExtension.class)
class KycServiceTest {

    @Mock
    private KycRequestRepository kycRequestRepository;

    @Mock
    private UserClient userClient;

    @InjectMocks
    private KycService kycService;

    @Test
    @DisplayName("Création réussie : vérifie l'utilisateur puis génère une demande au statut PENDING")
    void create_shouldCreatePendingRequest_whenUserHasNoRequest() {
        KycCreateRequest request = new KycCreateRequest("user-100");
        KycRequest savedEntity = KycRequest.builder()
                .id("kyc-1")
                .userId("user-100")
                .status(KycStatus.PENDING)
                .documents(new ArrayList<>())
                .build();

        when(userClient.getUserById("user-100"))
                .thenReturn(new UserSummaryResponse("user-100", "client1", "client1@digibank.com", false));
        when(kycRequestRepository.findByUserId("user-100")).thenReturn(Optional.empty());
        when(kycRequestRepository.save(any(KycRequest.class))).thenReturn(savedEntity);

        KycResponse response = kycService.create(request);

        assertThat(response.id()).isEqualTo("kyc-1");
        assertThat(response.userId()).isEqualTo("user-100");
        assertThat(response.status()).isEqualTo(KycStatus.PENDING);
        assertThat(response.documents()).isEmpty();
        verify(userClient).getUserById("user-100");
        verify(kycRequestRepository).save(any(KycRequest.class));
    }

    @Test
    @DisplayName("Création en doublon : lève DuplicateKycException si l'utilisateur a déjà une demande")
    void create_shouldThrowDuplicateKycException_whenUserAlreadyExists() {
        KycRequest existing = KycRequest.builder()
                .id("kyc-existing")
                .userId("user-100")
                .status(KycStatus.PENDING)
                .build();

        when(userClient.getUserById("user-100"))
                .thenReturn(new UserSummaryResponse("user-100", "client1", "client1@digibank.com", false));
        when(kycRequestRepository.findByUserId("user-100")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> kycService.create(new KycCreateRequest("user-100")))
                .isInstanceOf(DuplicateKycException.class)
                .hasMessageContaining("user-100");

        verify(kycRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Création refusée : lève UserNotFoundException si l'utilisateur n'existe pas dans USER-SERVICE")
    void create_shouldThrowUserNotFoundException_whenUserDoesNotExist() {
        when(userClient.getUserById("unknown-user"))
                .thenThrow(new UserNotFoundException("Utilisateur introuvable dans USER-SERVICE : unknown-user"));

        assertThatThrownBy(() -> kycService.create(new KycCreateRequest("unknown-user")))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("unknown-user");

        verify(kycRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("USER-SERVICE indisponible (fallback) : lève UserServiceUnavailableException")
    void create_shouldThrowUserServiceUnavailableException_whenFallbackTriggered() {
        when(userClient.getUserById("user-100"))
                .thenReturn(UserSummaryResponse.fallback("user-100"));

        assertThatThrownBy(() -> kycService.create(new KycCreateRequest("user-100")))
                .isInstanceOf(UserServiceUnavailableException.class)
                .hasMessageContaining("USER-SERVICE");

        verify(kycRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Transition valide : PENDING avec document -> UNDER_REVIEW")
    void submitForReview_shouldTransitionToUnderReview_whenPendingWithDocument() {
        KycDocument cin = KycDocument.builder()
                .type(DocumentType.CIN)
                .fileName("cin.pdf")
                .storagePath("/uploads/cin.pdf")
                .uploadedAt(LocalDateTime.now().minusMinutes(10))
                .build();

        KycRequest pendingRequest = KycRequest.builder()
                .id("kyc-2")
                .userId("user-200")
                .status(KycStatus.PENDING)
                .documents(new ArrayList<>(List.of(cin)))
                .build();

        when(kycRequestRepository.findById("kyc-2")).thenReturn(Optional.of(pendingRequest));
        when(kycRequestRepository.save(any(KycRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        KycResponse response = kycService.submitForReview("kyc-2");

        assertThat(response.status()).isEqualTo(KycStatus.UNDER_REVIEW);
        assertThat(response.submittedAt()).isNotNull();
        verify(kycRequestRepository).save(pendingRequest);
    }

    @Test
    @DisplayName("Transition invalide : soumission sans document lève InvalidKycStateException")
    void submitForReview_shouldThrowInvalidKycStateException_whenNoDocuments() {
        KycRequest pendingWithoutDocs = KycRequest.builder()
                .id("kyc-3")
                .userId("user-300")
                .status(KycStatus.PENDING)
                .documents(new ArrayList<>())
                .build();

        when(kycRequestRepository.findById("kyc-3")).thenReturn(Optional.of(pendingWithoutDocs));

        assertThatThrownBy(() -> kycService.submitForReview("kyc-3"))
                .isInstanceOf(InvalidKycStateException.class)
                .hasMessageContaining("document");

        verify(kycRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Transition invalide : ajout de document refusé si statut != PENDING")
    void addDocument_shouldThrowInvalidKycStateException_whenNotPending() {
        KycRequest underReview = KycRequest.builder()
                .id("kyc-4")
                .userId("user-400")
                .status(KycStatus.UNDER_REVIEW)
                .documents(new ArrayList<>())
                .build();

        when(kycRequestRepository.findById("kyc-4")).thenReturn(Optional.of(underReview));

        KycDocumentRequest docRequest = new KycDocumentRequest(
                DocumentType.SELFIE, "selfie.jpg", "/uploads/selfie.jpg");

        assertThatThrownBy(() -> kycService.addDocument("kyc-4", docRequest))
                .isInstanceOf(InvalidKycStateException.class);

        verify(kycRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Approbation invalide : impossible d'approuver sans passer par UNDER_REVIEW")
    void approve_shouldThrowInvalidKycStateException_whenStatusIsPending() {
        KycRequest pendingRequest = KycRequest.builder()
                .id("kyc-5")
                .userId("user-500")
                .status(KycStatus.PENDING)
                .documents(new ArrayList<>())
                .build();

        when(kycRequestRepository.findById("kyc-5")).thenReturn(Optional.of(pendingRequest));

        assertThatThrownBy(() -> kycService.approve("kyc-5", "agent-1"))
                .isInstanceOf(InvalidKycStateException.class)
                .hasMessageContaining("UNDER_REVIEW");

        verify(kycRequestRepository, never()).save(any());
    }
}
