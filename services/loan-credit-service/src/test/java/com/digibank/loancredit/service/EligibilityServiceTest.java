package com.digibank.loancredit.service;

import com.digibank.loancredit.client.KycClient;
import com.digibank.loancredit.client.KycStatusResponse;
import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.LoanItem;
import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.EligibilityResult;
import com.digibank.loancredit.repository.InstallmentRepository;
import com.digibank.loancredit.repository.LoanItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class EligibilityServiceTest {

    private KycClient kycClient;
    private LoanItemRepository loanItemRepository;
    private InstallmentRepository installmentRepository;
    private AmortizationService amortizationService;
    private EligibilityService eligibilityService;

    private LoanProduct activeProduct;

    @BeforeEach
    void setUp() {
        kycClient = Mockito.mock(KycClient.class);
        loanItemRepository = Mockito.mock(LoanItemRepository.class);
        installmentRepository = Mockito.mock(InstallmentRepository.class);
        amortizationService = new AmortizationService();

        eligibilityService = new EligibilityService(kycClient, loanItemRepository, installmentRepository, amortizationService);

        activeProduct = new LoanProduct("PERSO", "Personal", new BigDecimal("5.0"),
                new BigDecimal("1000.00"), new BigDecimal("10000.00"), 6, 24, true);
    }

    @Test
    @DisplayName("Should pass eligibility when all criteria are satisfied")
    void testEligibleSuccess() {
        when(kycClient.getKycStatus(1L)).thenReturn(new KycStatusResponse(1L, "VERIFIED", true, "LOW"));
        when(loanItemRepository.findByAccountId(100L)).thenReturn(Collections.emptyList());

        EligibilityResult result = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("5000.00"), 12, 1L, 100L);

        assertTrue(result.isEligible());
        assertNotNull(result.getCalculatedMonthlyPayment());
        assertTrue(result.getCalculatedMonthlyPayment().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    @DisplayName("Should fail when product is inactive")
    void testInactiveProduct() {
        activeProduct.deactivate();

        EligibilityResult result = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("5000.00"), 12, 1L, 100L);

        assertFalse(result.isEligible());
        assertEquals("PRODUCT_INACTIVE", result.getFailedCriteria());
        assertFalse(result.isCanReapply());
    }

    @Test
    @DisplayName("Should fail when amount is out of product bounds")
    void testAmountOutOfBounds() {
        // Below min
        EligibilityResult resBelow = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("500.00"), 12, 1L, 100L);
        assertFalse(resBelow.isEligible());
        assertEquals("AMOUNT_BELOW_MINIMUM", resBelow.getFailedCriteria());
        assertTrue(resBelow.isCanReapply());

        // Above max
        EligibilityResult resAbove = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("15000.00"), 12, 1L, 100L);
        assertFalse(resAbove.isEligible());
        assertEquals("AMOUNT_EXCEEDS_MAXIMUM", resAbove.getFailedCriteria());
        assertTrue(resAbove.isCanReapply());
    }

    @Test
    @DisplayName("Should fail when duration is out of product bounds")
    void testDurationOutOfBounds() {
        // Below min duration (6 months)
        EligibilityResult resBelow = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("2000.00"), 3, 1L, 100L);
        assertFalse(resBelow.isEligible());
        assertEquals("DURATION_BELOW_MINIMUM", resBelow.getFailedCriteria());

        // Above max duration (24 months)
        EligibilityResult resAbove = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("2000.00"), 36, 1L, 100L);
        assertFalse(resAbove.isEligible());
        assertEquals("DURATION_EXCEEDS_MAXIMUM", resAbove.getFailedCriteria());
    }

    @Test
    @DisplayName("Should fail when applicant KYC is not verified")
    void testKycNotVerified() {
        when(kycClient.getKycStatus(1L)).thenReturn(new KycStatusResponse(1L, "PENDING", false, "MEDIUM"));

        EligibilityResult result = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("5000.00"), 12, 1L, 100L);

        assertFalse(result.isEligible());
        assertEquals("KYC_NOT_VERIFIED", result.getFailedCriteria());
        assertTrue(result.isCanReapply());
    }

    @Test
    @DisplayName("Should fail when account has overdue installments")
    void testOverdueInstallments() {
        when(kycClient.getKycStatus(1L)).thenReturn(new KycStatusResponse(1L, "VERIFIED", true, "LOW"));

        LoanItem existingLoan = new LoanItem(1L, 10L, 100L, "LOAN-EXISTING",
                new BigDecimal("3000"), new BigDecimal("5.0"), LocalDate.now(), LocalDate.now().plusMonths(12));
        existingLoan.setId(55L);
        existingLoan.setStatus(LoanStatus.ACTIVE);

        when(loanItemRepository.findByAccountId(100L)).thenReturn(List.of(existingLoan));
        when(installmentRepository.countByLoanItemIdAndStatus(55L, InstallmentStatus.LATE)).thenReturn(2L);

        EligibilityResult result = eligibilityService.checkEligibility(
                activeProduct, new BigDecimal("5000.00"), 12, 1L, 100L);

        assertFalse(result.isEligible());
        assertEquals("UNPAID_LATE_INSTALLMENTS", result.getFailedCriteria());
        assertFalse(result.isCanReapply());
    }
}
