package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.Installment;
import com.digibank.loancredit.domain.model.LoanItem;
import com.digibank.loancredit.dto.InstallmentResponse;
import com.digibank.loancredit.dto.LoanItemResponse;
import com.digibank.loancredit.dto.RegisterPaymentRequest;
import com.digibank.loancredit.exception.BusinessValidationException;
import com.digibank.loancredit.exception.ResourceNotFoundException;
import com.digibank.loancredit.repository.InstallmentRepository;
import com.digibank.loancredit.repository.LoanItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class LoanItemService {

    private final LoanItemRepository loanItemRepository;
    private final InstallmentRepository installmentRepository;

    public LoanItemService(LoanItemRepository loanItemRepository, InstallmentRepository installmentRepository) {
        this.loanItemRepository = loanItemRepository;
        this.installmentRepository = installmentRepository;
    }

    @Transactional(readOnly = true)
    public LoanItemResponse getLoanItemById(Long id) {
        return new LoanItemResponse(getLoanItemEntity(id));
    }

    @Transactional(readOnly = true)
    public LoanItem getLoanItemEntity(Long id) {
        return loanItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan item not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public LoanItemResponse getLoanItemByContractNumber(String contractNumber) {
        LoanItem item = loanItemRepository.findByContractNumber(contractNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Loan item not found with contract number: " + contractNumber));
        return new LoanItemResponse(item);
    }

    @Transactional(readOnly = true)
    public Page<LoanItemResponse> getAllLoanItems(LoanStatus status, Pageable pageable) {
        Page<LoanItem> page = (status != null)
                ? loanItemRepository.findAll(pageable).map(i -> i.getStatus() == status ? i : null) // or repo query
                : loanItemRepository.findAll(pageable);
        return page.map(LoanItemResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<LoanItemResponse> getLoanItemsByAccount(Long accountId, Pageable pageable) {
        return loanItemRepository.findByAccountId(accountId, pageable).map(LoanItemResponse::new);
    }

    @Transactional(readOnly = true)
    public List<InstallmentResponse> getInstallments(Long loanItemId) {
        getLoanItemEntity(loanItemId); // verify exists
        return installmentRepository.findByLoanItemIdOrderByNumberAsc(loanItemId).stream()
                .map(InstallmentResponse::new)
                .toList();
    }

    /**
     * Saga action: Confirm and activate disbursement.
     */
    public LoanItemResponse disburse(Long loanItemId) {
        LoanItem item = getLoanItemEntity(loanItemId);
        item.disburse();
        LoanItem saved = loanItemRepository.save(item);
        return new LoanItemResponse(saved);
    }

    /**
     * Saga compensation: Cancel disbursement on account credit failure.
     */
    public LoanItemResponse cancelDisbursement(Long loanItemId, String reason) {
        LoanItem item = getLoanItemEntity(loanItemId);
        item.cancelDisbursement();
        LoanItem saved = loanItemRepository.save(item);
        return new LoanItemResponse(saved);
    }

    /**
     * Registers a payment on an active loan.
     * Decreases remaining balance and marks corresponding installments as paid.
     */
    public LoanItemResponse registerPayment(Long loanItemId, RegisterPaymentRequest request) {
        LoanItem item = getLoanItemEntity(loanItemId);
        BigDecimal paymentAmount = request.getAmount();

        if (item.getStatus() != LoanStatus.ACTIVE) {
            throw new BusinessValidationException("INVALID_LOAN_STATUS",
                    "Payments can only be registered on ACTIVE loans. Current status is: " + item.getStatus());
        }

        List<Installment> unpaidInstallments = installmentRepository
                .findByLoanItemIdOrderByNumberAsc(loanItemId)
                .stream()
                .filter(i -> i.getStatus() == InstallmentStatus.PENDING || i.getStatus() == InstallmentStatus.LATE)
                .toList();

        if (unpaidInstallments.isEmpty()) {
            item.close();
            return new LoanItemResponse(loanItemRepository.save(item));
        }

        BigDecimal remainingToApply = paymentAmount;
        for (Installment installment : unpaidInstallments) {
            if (remainingToApply.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            if (remainingToApply.compareTo(installment.getAmount()) >= 0) {
                installment.markPaid();
                installmentRepository.save(installment);
                remainingToApply = remainingToApply.subtract(installment.getAmount());
            } else {
                // Partial installment payment: mark as paid if close, or just decrease remaining loan balance
                break;
            }
        }

        item.registerPayment(paymentAmount);
        LoanItem saved = loanItemRepository.save(item);
        return new LoanItemResponse(saved);
    }
}
