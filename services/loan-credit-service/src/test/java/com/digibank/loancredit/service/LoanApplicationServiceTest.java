package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.LoanApplication;
import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.*;
import com.digibank.loancredit.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LoanApplicationServiceTest {

    private LoanApplicationRepository applicationRepository;
    private LoanApplicationHistoryRepository historyRepository;
    private LoanDecisionRepository decisionRepository;
    private LoanProductRepository productRepository;
    private LoanItemRepository loanItemRepository;
    private EligibilityService eligibilityService;
    private AmortizationService amortizationService;
    private OutboxPublisherService outboxPublisherService;

    private LoanApplicationService applicationService;
    private LoanProduct sampleProduct;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(LoanApplicationRepository.class);
        historyRepository = mock(LoanApplicationHistoryRepository.class);
        decisionRepository = mock(LoanDecisionRepository.class);
        productRepository = mock(LoanProductRepository.class);
        loanItemRepository = mock(LoanItemRepository.class);
        eligibilityService = mock(EligibilityService.class);
        amortizationService = new AmortizationService();
        outboxPublisherService = mock(OutboxPublisherService.class);

        applicationService = new LoanApplicationService(
                applicationRepository,
                historyRepository,
                decisionRepository,
                productRepository,
                loanItemRepository,
                eligibilityService,
                amortizationService,
                outboxPublisherService
        );

        sampleProduct = new LoanProduct("AUTO_01", "Auto Loan", new BigDecimal("4.5"),
                new BigDecimal("5000.00"), new BigDecimal("50000.00"), 12, 60, true);
        sampleProduct.setId(10L);
    }

    @Test
    @DisplayName("Submit application - eligible")
    void testSubmitEligibleApplication() {
        SubmitLoanApplicationRequest request = new SubmitLoanApplicationRequest(
                10L, 200L, new BigDecimal("15000.00"), 24, "Car purchase");

        when(productRepository.findById(10L)).thenReturn(Optional.of(sampleProduct));
        when(eligibilityService.checkEligibility(eq(sampleProduct), any(), eq(24), eq(1L), eq(200L)))
                .thenReturn(EligibilityResult.eligible(new BigDecimal("650.00")));

        when(applicationRepository.save(any(LoanApplication.class))).thenAnswer(invocation -> {
            LoanApplication app = invocation.getArgument(0);
            app.setId(1L);
            return app;
        });

        LoanApplicationResponse response = applicationService.submitApplication(request, 1L, "client1");

        assertNotNull(response);
        assertEquals(ApplicationStatus.SUBMITTED, response.getStatus());
        assertEquals(new BigDecimal("650.00"), response.getMonthlyPayment());

        verify(historyRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("Submit application - ineligible")
    void testSubmitIneligibleApplication() {
        SubmitLoanApplicationRequest request = new SubmitLoanApplicationRequest(
                10L, 200L, new BigDecimal("70000.00"), 24, "Luxury car");

        when(productRepository.findById(10L)).thenReturn(Optional.of(sampleProduct));
        when(eligibilityService.checkEligibility(eq(sampleProduct), any(), eq(24), eq(1L), eq(200L)))
                .thenReturn(EligibilityResult.ineligible("AMOUNT_EXCEEDS_MAXIMUM", "Amount exceeds max", true));

        when(applicationRepository.save(any(LoanApplication.class))).thenAnswer(invocation -> {
            LoanApplication app = invocation.getArgument(0);
            app.setId(2L);
            return app;
        });

        LoanApplicationResponse response = applicationService.submitApplication(request, 1L, "client1");

        assertNotNull(response);
        assertEquals(ApplicationStatus.INELIGIBLE, response.getStatus());
        verify(historyRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("Agent approves application - creates LoanDecision, LoanItem with installments, and OutboxEvent")
    void testApproveApplication() {
        LoanApplication app = new LoanApplication(10L, 1L, 200L, null, new BigDecimal("10000.00"), 12, "Purchase");
        app.setId(100L);
        app.setStatus(ApplicationStatus.UNDER_REVIEW);

        when(applicationRepository.findById(100L)).thenReturn(Optional.of(app));
        when(productRepository.findById(10L)).thenReturn(Optional.of(sampleProduct));
        when(loanItemRepository.save(any())).thenAnswer(invocation -> {
            var item = (com.digibank.loancredit.domain.model.LoanItem) invocation.getArgument(0);
            item.setId(500L);
            return item;
        });
        when(decisionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        LoanDecisionRequest decisionRequest = new LoanDecisionRequest(true, "All documents verified and good credit score");

        LoanDecisionResponse res = applicationService.decideApplication(100L, 2L, "agent1", decisionRequest);

        assertTrue(res.isApproved());
        assertEquals(ApplicationStatus.APPROVED, app.getStatus());

        // Verify LoanItem was created with 12 installments
        ArgumentCaptor<com.digibank.loancredit.domain.model.LoanItem> itemCaptor =
                ArgumentCaptor.forClass(com.digibank.loancredit.domain.model.LoanItem.class);
        verify(loanItemRepository).save(itemCaptor.capture());
        com.digibank.loancredit.domain.model.LoanItem savedItem = itemCaptor.getValue();

        assertEquals(LoanStatus.PENDING_DISBURSEMENT, savedItem.getStatus());
        assertEquals(12, savedItem.getInstallments().size());
        assertEquals(new BigDecimal("10000.00"), savedItem.getPrincipal());

        // Verify outbox event was created for choreography
        verify(outboxPublisherService, times(1)).createOutboxEvent(
                eq("LoanItem"), eq("500"), eq("LoanApproved"), any());
    }

    @Test
    @DisplayName("Applicant withdraws pending application")
    void testWithdrawApplication() {
        LoanApplication app = new LoanApplication(10L, 1L, 200L, null, new BigDecimal("10000.00"), 12, "Purchase");
        app.setId(100L);
        app.setStatus(ApplicationStatus.SUBMITTED);

        when(applicationRepository.findById(100L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        LoanApplicationResponse response = applicationService.withdrawApplication(100L, 1L, "client1");

        assertEquals(ApplicationStatus.WITHDRAWN, response.getStatus());
        verify(historyRepository, times(1)).save(any());
    }
}
