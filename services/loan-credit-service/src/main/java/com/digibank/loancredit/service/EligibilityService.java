package com.digibank.loancredit.service;

import com.digibank.loancredit.client.AccountValidationResponse;
import com.digibank.loancredit.client.BankAccountClient;
import com.digibank.loancredit.client.KycClient;
import com.digibank.loancredit.client.KycStatusResponse;
import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.LoanItem;
import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.EligibilityResult;
import com.digibank.loancredit.repository.InstallmentRepository;
import com.digibank.loancredit.repository.LoanItemRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EligibilityService {

    private static final Logger log = LoggerFactory.getLogger(EligibilityService.class);

    private final KycClient kycClient;
    private final LoanItemRepository loanItemRepository;
    private final InstallmentRepository installmentRepository;
    private final AmortizationService amortizationService;

    @Value("${loan.eligibility.max-active-loans:2}")
    private int maxActiveLoans = 2;

    @Value("${loan.eligibility.kyc-check-enabled:true}")
    private boolean kycCheckEnabled = true;

    @Value("${loan.eligibility.account-check-enabled:true}")
    private boolean accountCheckEnabled = true;

    @Value("${loan.eligibility.max-payment-to-income-ratio:0.40}")
    private BigDecimal maxPaymentToIncomeRatio = new BigDecimal("0.40");

    @Autowired(required = false)
    private BankAccountClient bankAccountClient;

    public EligibilityService(KycClient kycClient,
                              LoanItemRepository loanItemRepository,
                              InstallmentRepository installmentRepository,
                              AmortizationService amortizationService) {
        this.kycClient = kycClient;
        this.loanItemRepository = loanItemRepository;
        this.installmentRepository = installmentRepository;
        this.amortizationService = amortizationService;
    }

    public EligibilityResult checkEligibility(LoanProduct product, BigDecimal requestedAmount,
                                             int durationMonths, Long applicantId, Long accountId) {
        return checkEligibility(product, requestedAmount, durationMonths, applicantId, accountId, null);
    }

    public EligibilityResult checkEligibility(LoanProduct product, BigDecimal requestedAmount,
                                              int durationMonths, Long applicantId, Long accountId,
                                              BigDecimal declaredMonthlyIncome) {
        // 1. Check Product Active
        if (!product.isActive()) {
            return EligibilityResult.ineligible(
                    "PRODUCT_INACTIVE",
                    "The selected loan product is currently inactive.",
                    false
            );
        }

        // 2. Check Amount Bounds
        if (requestedAmount.compareTo(product.getMinAmount()) < 0) {
            return EligibilityResult.ineligible(
                    "AMOUNT_BELOW_MINIMUM",
                    String.format("Requested amount %s is below product minimum %s.", requestedAmount, product.getMinAmount()),
                    true
            );
        }
        if (requestedAmount.compareTo(product.getMaxAmount()) > 0) {
            return EligibilityResult.ineligible(
                    "AMOUNT_EXCEEDS_MAXIMUM",
                    String.format("Requested amount %s exceeds product maximum %s.", requestedAmount, product.getMaxAmount()),
                    true
            );
        }

        // 3. Check Duration Bounds
        if (durationMonths < product.getMinDurationMonths()) {
            return EligibilityResult.ineligible(
                    "DURATION_BELOW_MINIMUM",
                    String.format("Duration %d months is below minimum allowed (%d months).", durationMonths, product.getMinDurationMonths()),
                    true
            );
        }
        if (durationMonths > product.getMaxDurationMonths()) {
            return EligibilityResult.ineligible(
                    "DURATION_EXCEEDS_MAXIMUM",
                    String.format("Duration %d months exceeds maximum allowed (%d months).", durationMonths, product.getMaxDurationMonths()),
                    true
            );
        }

        // 4. KYC Status Check via OpenFeign
        if (kycCheckEnabled && applicantId != null) {
            try {
                KycStatusResponse kycStatus = kycClient.getKycStatus(applicantId);
                if (kycStatus == null || !kycStatus.isVerified()) {
                    return EligibilityResult.ineligible(
                            "KYC_NOT_VERIFIED",
                            "Applicant identity verification is not completed (KYC status must be verified).",
                            true
                    );
                }
            } catch (Exception e) {
                log.warn("Error contacting KYC service for applicant {}: {}", applicantId, e.getMessage());
                // Fallback can either allow or reject depending on strictness
            }
        }

        // 4b. Bank Account Status Check via OpenFeign
        if (bankAccountClient != null && accountCheckEnabled && accountId != null) {
            try {
                AccountValidationResponse account = bankAccountClient.validateAccount(accountId);
                if (account == null || !account.valid()) {
                    return EligibilityResult.ineligible(
                            "ACCOUNT_INVALID",
                            "Target disbursement bank account " + accountId + " is not active.",
                            true
                    );
                }
            } catch (FeignException.NotFound e) {
                return EligibilityResult.ineligible(
                        "ACCOUNT_NOT_FOUND",
                        "Target disbursement bank account " + accountId + " does not exist.",
                        true
                );
            } catch (Exception e) {
                log.warn("Error contacting Bank Account service for account {}: {}", accountId, e.getMessage());
            }
        }

        // 5. Check Active Loans and Late Installments for the applicant / account
        if (accountId != null) {
            List<LoanItem> activeLoans = loanItemRepository.findByAccountId(accountId).stream()
                    .filter(item -> item.getStatus() == LoanStatus.ACTIVE)
                    .toList();

            if (activeLoans.size() >= maxActiveLoans) {
                return EligibilityResult.ineligible(
                        "MAX_ACTIVE_LOANS_EXCEEDED",
                        String.format("Applicant already has %d active loans (limit is %d).", activeLoans.size(), maxActiveLoans),
                        false
                );
            }

            // Check if any active loan has late installments
            for (LoanItem item : activeLoans) {
                long lateCount = installmentRepository.countByLoanItemIdAndStatus(item.getId(), InstallmentStatus.LATE);
                if (lateCount > 0) {
                    return EligibilityResult.ineligible(
                            "UNPAID_LATE_INSTALLMENTS",
                            "Applicant has " + lateCount + " overdue loan installment(s) that must be settled first.",
                            false
                    );
                }
            }
        }

        // Calculation of monthly payment
        BigDecimal monthlyPayment = amortizationService.calculateMonthlyPayment(
                requestedAmount, product.getInterestRate(), durationMonths);

        if (declaredMonthlyIncome != null && declaredMonthlyIncome.signum() > 0
                && monthlyPayment.compareTo(declaredMonthlyIncome.multiply(maxPaymentToIncomeRatio)) > 0) {
            BigDecimal ratio = monthlyPayment.divide(declaredMonthlyIncome, 4, java.math.RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
            return EligibilityResult.ineligible(
                    "PAYMENT_TO_INCOME_RATIO_EXCEEDED",
                    String.format("Estimated monthly payment uses %s%% of declared monthly income; the configured limit is %s%%.",
                            ratio.stripTrailingZeros().toPlainString(),
                            maxPaymentToIncomeRatio.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString()),
                    true
            );
        }

        return EligibilityResult.eligible(monthlyPayment);
    }
}
