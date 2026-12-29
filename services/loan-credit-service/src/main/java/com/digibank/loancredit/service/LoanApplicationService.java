package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.*;
import com.digibank.loancredit.dto.*;
import com.digibank.loancredit.exception.BusinessValidationException;
import com.digibank.loancredit.exception.ResourceNotFoundException;
import com.digibank.loancredit.exception.UnauthorizedOperationException;
import com.digibank.loancredit.kafka.events.LoanApprovedEvent;
import com.digibank.loancredit.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class LoanApplicationService {

    private final LoanApplicationRepository applicationRepository;
    private final LoanApplicationHistoryRepository historyRepository;
    private final LoanDecisionRepository decisionRepository;
    private final LoanProductRepository productRepository;
    private final LoanItemRepository loanItemRepository;
    private final EligibilityService eligibilityService;
    private final AmortizationService amortizationService;
    private final OutboxPublisherService outboxPublisherService;

    public LoanApplicationService(LoanApplicationRepository applicationRepository,
                                  LoanApplicationHistoryRepository historyRepository,
                                  LoanDecisionRepository decisionRepository,
                                  LoanProductRepository productRepository,
                                  LoanItemRepository loanItemRepository,
                                  EligibilityService eligibilityService,
                                  AmortizationService amortizationService,
                                  OutboxPublisherService outboxPublisherService) {
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.decisionRepository = decisionRepository;
        this.productRepository = productRepository;
        this.loanItemRepository = loanItemRepository;
        this.eligibilityService = eligibilityService;
        this.amortizationService = amortizationService;
        this.outboxPublisherService = outboxPublisherService;
    }

    public LoanApplicationResponse submitApplication(SubmitLoanApplicationRequest request, Long applicantId, String username) {
        LoanProduct product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found with id: " + request.getProductId()));

        EligibilityResult eligibility = eligibilityService.checkEligibility(
                product, request.getRequestedAmount(), request.getDurationMonths(), applicantId, request.getAccountId(), request.getMonthlyIncome());

        LoanApplication application = new LoanApplication(
                product.getId(),
                applicantId,
                request.getAccountId(),
                null,
                request.getRequestedAmount(),
                request.getDurationMonths(),
                request.getPurpose()
        );
        application.setDeclaredMonthlyIncome(request.getMonthlyIncome());

        if (eligibility.isEligible()) {
            application.setMonthlyPayment(eligibility.getCalculatedMonthlyPayment());
            application.setStatus(ApplicationStatus.SUBMITTED);
        } else {
            application.setStatus(ApplicationStatus.INELIGIBLE);
            application.markIneligible();
        }

        LoanApplication savedApp = applicationRepository.save(application);

        // Record history
        LoanApplicationHistory history = new LoanApplicationHistory(
                savedApp.getId(),
                null,
                savedApp.getStatus(),
                eligibility.getFailedCriteria(),
                eligibility.getMessage(),
                eligibility.isCanReapply(),
                username != null ? username : "CLIENT"
        );
        historyRepository.save(history);

        return new LoanApplicationResponse(savedApp, product);
    }

    public LoanApplicationResponse reapplyApplication(ReapplyLoanApplicationRequest request, Long applicantId, String username) {
        LoanApplication previousApp = applicationRepository.findById(request.getPreviousApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Previous loan application not found: " + request.getPreviousApplicationId()));

        if (!previousApp.getApplicantId().equals(applicantId)) {
            throw new UnauthorizedOperationException("You cannot reapply on another applicant's loan application.");
        }

        if (previousApp.getStatus() != ApplicationStatus.INELIGIBLE && previousApp.getStatus() != ApplicationStatus.REJECTED) {
            throw new BusinessValidationException("INVALID_REAPPLY_STATUS",
                    "Can only reapply for applications with status INELIGIBLE or REJECTED. Current status: " + previousApp.getStatus());
        }

        List<LoanApplicationHistory> histories = historyRepository.findByApplicationIdOrderByChangedAtDesc(previousApp.getId());
        if (!histories.isEmpty() && !histories.get(0).isCanReapply()) {
            throw new BusinessValidationException("REAPPLY_NOT_ALLOWED",
                    "Reapplication is not permitted based on the latest review decision.");
        }

        LoanProduct product = productRepository.findById(previousApp.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found: " + previousApp.getProductId()));

        EligibilityResult eligibility = eligibilityService.checkEligibility(
                product, request.getRequestedAmount(), request.getDurationMonths(), applicantId, previousApp.getAccountId(), request.getMonthlyIncome());

        LoanApplication newApp = new LoanApplication(
                product.getId(),
                applicantId,
                previousApp.getAccountId(),
                previousApp.getId(),
                request.getRequestedAmount(),
                request.getDurationMonths(),
                request.getPurpose()
        );
        newApp.setDeclaredMonthlyIncome(request.getMonthlyIncome());

        if (eligibility.isEligible()) {
            newApp.setMonthlyPayment(eligibility.getCalculatedMonthlyPayment());
            newApp.setStatus(ApplicationStatus.SUBMITTED);
        } else {
            newApp.setStatus(ApplicationStatus.INELIGIBLE);
            newApp.markIneligible();
        }

        LoanApplication savedNewApp = applicationRepository.save(newApp);

        LoanApplicationHistory history = new LoanApplicationHistory(
                savedNewApp.getId(),
                null,
                savedNewApp.getStatus(),
                eligibility.getFailedCriteria(),
                "Reapplication: " + eligibility.getMessage(),
                eligibility.isCanReapply(),
                username != null ? username : "CLIENT"
        );
        historyRepository.save(history);

        return new LoanApplicationResponse(savedNewApp, product);
    }

    public LoanApplicationResponse startReview(Long applicationId, Long agentId, String agentUsername) {
        LoanApplication app = getApplicationEntity(applicationId);
        ApplicationStatus previousStatus = app.getStatus();
        app.startReview();
        LoanApplication updated = applicationRepository.save(app);

        LoanApplicationHistory history = new LoanApplicationHistory(
                app.getId(),
                previousStatus,
                ApplicationStatus.UNDER_REVIEW,
                null,
                "Bank agent " + (agentUsername != null ? agentUsername : agentId) + " started review",
                true,
                agentUsername != null ? agentUsername : "AGENT"
        );
        historyRepository.save(history);

        LoanProduct product = productRepository.findById(app.getProductId()).orElse(null);
        return new LoanApplicationResponse(updated, product);
    }

    public LoanDecisionResponse decideApplication(Long applicationId, Long agentId, String agentUsername, LoanDecisionRequest request) {
        LoanApplication app = getApplicationEntity(applicationId);
        if (app.getStatus() != ApplicationStatus.SUBMITTED && app.getStatus() != ApplicationStatus.UNDER_REVIEW) {
            throw new BusinessValidationException("INVALID_STATUS_FOR_DECISION",
                    "Application cannot be decided in status: " + app.getStatus());
        }

        ApplicationStatus previousStatus = app.getStatus();
        boolean approved = Boolean.TRUE.equals(request.getApproved());

        if (approved) {
            app.approve(agentId);
        } else {
            app.reject(agentId, request.getComment());
        }
        applicationRepository.save(app);

        LoanDecision decision = new LoanDecision(app.getId(), agentId, approved, request.getComment());
        LoanDecision savedDecision = decisionRepository.save(decision);

        // Record history
        LoanApplicationHistory history = new LoanApplicationHistory(
                app.getId(),
                previousStatus,
                app.getStatus(),
                approved ? null : "AGENT_REJECTED",
                request.getComment() != null ? request.getComment() : (approved ? "Approved by bank agent" : "Rejected by bank agent"),
                !approved,
                agentUsername != null ? agentUsername : "AGENT"
        );
        historyRepository.save(history);

        // If approved: create LoanItem, generate installments, and publish LoanApproved outbox event!
        if (approved) {
            LoanProduct product = productRepository.findById(app.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + app.getProductId()));

            String contractNumber = generateContractNumber();
            LocalDate startDate = LocalDate.now();
            LocalDate endDate = startDate.plusMonths(app.getDurationMonths());

            LoanItem loanItem = new LoanItem(
                    product.getId(),
                    app.getId(),
                    app.getAccountId(),
                    contractNumber,
                    app.getRequestedAmount(),
                    product.getInterestRate(),
                    startDate,
                    endDate
            );

            // Generate amortization schedule installments
            List<AmortizationScheduleItem> schedule = amortizationService.generateSchedule(
                    app.getRequestedAmount(),
                    product.getInterestRate(),
                    app.getDurationMonths(),
                    startDate
            );

            for (AmortizationScheduleItem item : schedule) {
                Installment inst = new Installment(
                        loanItem,
                        item.getNumber(),
                        item.getDueDate(),
                        item.getPaymentAmount(),
                        item.getPrincipalPart(),
                        item.getInterestPart()
                );
                loanItem.addInstallment(inst);
            }

            LoanItem savedItem = loanItemRepository.save(loanItem);

            // Create Outbox Event for LoanApproved event
            String reference = "LOAN-APP-" + app.getId() + "-" + UUID.randomUUID().toString().substring(0, 8);
            LoanApprovedEvent event = new LoanApprovedEvent(
                    UUID.randomUUID().toString(),
                    reference,
                    app.getId(),
                    savedItem.getId(),
                    app.getApplicantId(),
                    app.getAccountId(),
                    savedItem.getContractNumber(),
                    savedItem.getPrincipal()
            );

            outboxPublisherService.createOutboxEvent(
                    "LoanItem",
                    savedItem.getId().toString(),
                    "LoanApproved",
                    event
            );
        }

        return new LoanDecisionResponse(savedDecision);
    }

    public LoanApplicationResponse withdrawApplication(Long applicationId, Long applicantId, String username) {
        LoanApplication app = getApplicationEntity(applicationId);
        if (!app.getApplicantId().equals(applicantId)) {
            throw new UnauthorizedOperationException("You can only withdraw your own applications.");
        }

        ApplicationStatus previousStatus = app.getStatus();
        app.withdraw();
        LoanApplication updated = applicationRepository.save(app);

        LoanApplicationHistory history = new LoanApplicationHistory(
                app.getId(),
                previousStatus,
                ApplicationStatus.WITHDRAWN,
                null,
                "Withdrawn by applicant",
                true,
                username != null ? username : "CLIENT"
        );
        historyRepository.save(history);

        LoanProduct product = productRepository.findById(app.getProductId()).orElse(null);
        return new LoanApplicationResponse(updated, product);
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getApplicationById(Long id) {
        LoanApplication app = getApplicationEntity(id);
        LoanProduct product = productRepository.findById(app.getProductId()).orElse(null);
        return new LoanApplicationResponse(app, product);
    }

    @Transactional(readOnly = true)
    public LoanApplication getApplicationEntity(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public Page<LoanApplicationResponse> getAllApplications(ApplicationStatus status, Pageable pageable) {
        Page<LoanApplication> page = (status != null)
                ? applicationRepository.findByStatus(status, pageable)
                : applicationRepository.findAll(pageable);

        return page.map(app -> {
            LoanProduct prod = productRepository.findById(app.getProductId()).orElse(null);
            return new LoanApplicationResponse(app, prod);
        });
    }

    @Transactional(readOnly = true)
    public Page<LoanApplicationResponse> getMyApplications(Long applicantId, Pageable pageable) {
        return applicationRepository.findByApplicantId(applicantId, pageable)
                .map(app -> {
                    LoanProduct prod = productRepository.findById(app.getProductId()).orElse(null);
                    return new LoanApplicationResponse(app, prod);
                });
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationHistoryResponse> getApplicationHistory(Long applicationId) {
        return historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
                .map(LoanApplicationHistoryResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanDecisionResponse getApplicationDecision(Long applicationId) {
        LoanDecision decision = decisionRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("No decision found for application id: " + applicationId));
        return new LoanDecisionResponse(decision);
    }

    private String generateContractNumber() {
        return String.format("LOAN-%s-%s", Year.now().getValue(), UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }
}
