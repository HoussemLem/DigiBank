package com.digibank.transaction.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.digibank.transaction.client.AccountDto;
import com.digibank.transaction.dto.*;
import com.digibank.transaction.domain.model.Transfer;
import com.digibank.transaction.domain.model.TransferValidation;
import com.digibank.transaction.domain.enums.TransferStatus;
import com.digibank.transaction.domain.enums.ValidationType;
import com.digibank.transaction.exception.BusinessException;
import com.digibank.transaction.exception.ResourceNotFoundException;
import com.digibank.transaction.repository.TransferRepository;
import com.digibank.transaction.repository.TransferStatusHistoryRepository;
import com.digibank.transaction.repository.TransferValidationRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferServiceImpl implements ITransferService {

    private static final DateTimeFormatter REF_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final TransferRepository transferRepository;
    private final TransferValidationRepository validationRepository;
    private final TransferStatusHistoryRepository historyRepository;
    private final BankAccountGateway bankAccount;
    private final ApplicationEventPublisher events;

    @Value("${app.transfer.daily-limit:5000}")
    private BigDecimal dailyLimit;

    @Value("${app.transfer.high-value-approval-threshold:3000}")
    private BigDecimal highValueApprovalThreshold;

    // =================================================================== CRUD

    @Override
    @Transactional
    public TransferResponse create(TransferRequest request) {
        return create(request, null);
    }

    @Override
    @Transactional
    public TransferResponse create(TransferRequest request, String idempotencyKey) {
        Long targetAccountId = resolveTargetAccountId(request);
        String key = idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim();
        if (key != null) {
            if (key.length() > 120) throw new BusinessException("Idempotency-Key must be 120 characters or fewer");
            Optional<Transfer> existing = transferRepository.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                Transfer previous = existing.get();
                boolean sameRequest = previous.getSourceAccountId().equals(request.sourceAccountId())
                        && previous.getTargetAccountId().equals(targetAccountId)
                        && previous.getClientId().equals(request.clientId())
                        && previous.getAmount().compareTo(request.amount()) == 0
                        && previous.getCurrency().equalsIgnoreCase(request.currency() == null ? "TND" : request.currency());
                if (!sameRequest) throw new BusinessException("This Idempotency-Key was already used for a different transfer");
                return TransferResponse.from(previous);
            }
        }
        Transfer transfer = Transfer.builder()
                .reference(generateReference())
                .idempotencyKey(key)
                .sourceAccountId(request.sourceAccountId())
                .targetAccountId(targetAccountId)
                .clientId(request.clientId())
                .amount(request.amount())
                .currency(request.currency() == null ? "TND" : request.currency())
                .description(request.description())
                .type(request.type())
                .createdAt(LocalDateTime.now())
                .build();
        transfer.changeStatus(TransferStatus.PENDING, "Transfer created");
        Transfer saved = transferRepository.save(transfer);
        log.info("Transfer {} created ({} {} from {} to {})", saved.getReference(), saved.getAmount(),
                saved.getCurrency(), saved.getSourceAccountId(), saved.getTargetAccountId());
        return TransferResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransferResponse> findAll(String clientId, TransferStatus status, Long accountId) {
        List<Transfer> transfers;
        if (clientId != null) {
            transfers = transferRepository.findByClientIdOrderByCreatedAtDesc(clientId);
        } else if (accountId != null) {
            transfers = transferRepository.findBySourceAccountIdOrTargetAccountIdOrderByCreatedAtDesc(accountId, accountId);
        } else if (status != null) {
            transfers = transferRepository.findByStatusOrderByCreatedAtDesc(status);
        } else {
            transfers = transferRepository.findAll();
        }
        return transfers.stream()
                .filter(t -> status == null || t.getStatus() == status)
                .map(TransferResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TransferResponse findById(Long id) {
        return TransferResponse.from(getOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public TransferResponse findByReference(String reference) {
        return transferRepository.findByReference(reference)
                .map(TransferResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer with reference " + reference + " not found"));
    }

    @Override
    @Transactional
    public TransferResponse update(Long id, TransferRequest request) {
        Transfer transfer = getOrThrow(id);
        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessException("Only a PENDING transfer can be modified (current status: " + transfer.getStatus() + ")");
        }
        transfer.setSourceAccountId(request.sourceAccountId());
        transfer.setTargetAccountId(resolveTargetAccountId(request));
        transfer.setClientId(request.clientId());
        transfer.setAmount(request.amount());
        transfer.setCurrency(request.currency() == null ? transfer.getCurrency() : request.currency());
        transfer.setDescription(request.description());
        transfer.setType(request.type());
        return TransferResponse.from(transfer);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Transfer transfer = getOrThrow(id);
        if (transfer.getStatus() == TransferStatus.COMPLETED) {
            throw new BusinessException("A COMPLETED transfer cannot be deleted: money has already moved (audit)");
        }
        transferRepository.delete(transfer);
    }

    // ====================================================== Business actions

    /**
     * Runs every check and records it as a TransferValidation.
     * All checks passed -> VALIDATED, otherwise -> REJECTED.
     */
    @Override
    @Transactional
    public TransferResponse validate(Long id) {
        Transfer transfer = getOrThrow(id);
        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessException("Only a PENDING transfer can be validated (current status: " + transfer.getStatus() + ")");
        }

        boolean allPassed = true;

        // 1. Source and target must be different
        boolean sameAccount = transfer.getSourceAccountId().equals(transfer.getTargetAccountId());
        allPassed &= record(transfer, ValidationType.SAME_ACCOUNT, !sameAccount,
                sameAccount ? "Source and target accounts are the same" : "Source and target are different");

        // 2. Both accounts exist and are ACTIVE (Bank Account)
        Optional<AccountDto> source = bankAccount.findAccount(transfer.getSourceAccountId());
        Optional<AccountDto> target = bankAccount.findAccount(transfer.getTargetAccountId());
        String statusProblem = accountProblem("Source", transfer.getSourceAccountId(), source);
        if (statusProblem == null) statusProblem = accountProblem("Target", transfer.getTargetAccountId(), target);
        target.ifPresent(account -> transfer.setRecipientUserId(account.ownerId()));
        allPassed &= record(transfer, ValidationType.ACCOUNT_STATUS, statusProblem == null,
                statusProblem == null ? "Both accounts are active" : statusProblem);

        // 3. Enough money on the source account (Bank Account)
        if (source.isPresent()) {
            BigDecimal balance = source.get().effectiveBalance();
            boolean enough = balance != null && balance.compareTo(transfer.getAmount()) >= 0;
            allPassed &= record(transfer, ValidationType.BALANCE_CHECK, enough,
                    enough ? "Sufficient balance" : "Insufficient balance (available: " + balance + ")");
        } else {
            allPassed &= record(transfer, ValidationType.BALANCE_CHECK, false, "Source account not found");
        }

        // 4. Daily limit (local business rule of the Transfer service)
        BigDecimal alreadySent = transferRepository.sumByStatusSince(
                transfer.getSourceAccountId(), TransferStatus.COMPLETED, LocalDate.now().atStartOfDay());
        BigDecimal total = alreadySent.add(transfer.getAmount());
        boolean underLimit = total.compareTo(dailyLimit) <= 0;
        allPassed &= record(transfer, ValidationType.DAILY_LIMIT, underLimit,
                underLimit ? "Daily total " + total + " / " + dailyLimit
                        : "Daily limit exceeded: " + total + " > " + dailyLimit);

        if (allPassed) {
            if (transfer.getAmount().compareTo(highValueApprovalThreshold) >= 0) {
                transfer.changeStatus(TransferStatus.AWAITING_APPROVAL,
                        "Checks passed; second approval required for a high-value transfer");
            } else {
                transfer.changeStatus(TransferStatus.VALIDATED, "All checks passed");
            }
        } else {
            transfer.changeStatus(TransferStatus.REJECTED, "At least one check failed");
        }
        return TransferResponse.from(transfer);
    }

    /**
     * Moves the money: debit source, then credit target (through Bank Account).
     * If the credit fails, the source is re-credited (compensation) and the transfer becomes FAILED.
     */
    @Override
    @Transactional
    public TransferResponse execute(Long id) {
        Transfer transfer = getOrThrow(id);
        if (transfer.getStatus() != TransferStatus.VALIDATED) {
            throw new BusinessException("Only a VALIDATED transfer can be executed (current status: " + transfer.getStatus() + ")");
        }
        String ref = transfer.getReference();

        try {
            bankAccount.debit(transfer.getSourceAccountId(), transfer.getAmount(), ref);
        } catch (Exception e) {
            log.error("Debit failed for transfer {}", ref, e);
            transfer.changeStatus(TransferStatus.FAILED, "Debit of the source account failed");
            return TransferResponse.from(transfer);
        }

        try {
            bankAccount.credit(transfer.getTargetAccountId(), transfer.getAmount(), ref);
        } catch (Exception e) {
            log.error("Credit failed for transfer {}, compensating", ref, e);
            try {
                bankAccount.credit(transfer.getSourceAccountId(), transfer.getAmount(), ref + "-REFUND");
                transfer.changeStatus(TransferStatus.FAILED, "Credit failed, source account refunded");
            } catch (Exception refundError) {
                log.error("Compensation failed for transfer {}", ref, refundError);
                transfer.changeStatus(TransferStatus.FAILED, "Credit failed and refund failed: manual action required");
            }
            return TransferResponse.from(transfer);
        }

        transfer.setCompletedAt(LocalDateTime.now());
        transfer.changeStatus(TransferStatus.COMPLETED, "Money transferred");
        if (transfer.getRecipientUserId() != null) {
            events.publishEvent(new TransferCompletedEvent(transfer.getReference(), transfer.getRecipientUserId(),
                    transfer.getAmount(), transfer.getCurrency()));
        }
        log.info("Transfer {} completed", ref);
        return TransferResponse.from(transfer);
    }

    @Override
    @Transactional
    public TransferResponse approveHighValue(Long id, String approver) {
        Transfer transfer = getOrThrow(id);
        if (transfer.getStatus() != TransferStatus.AWAITING_APPROVAL) {
            throw new BusinessException("Only a transfer awaiting second approval can be approved");
        }
        if (approver == null || approver.isBlank()) throw new BusinessException("An authenticated approving agent is required");
        if (approver.equalsIgnoreCase(transfer.getClientId())) {
            throw new BusinessException("The transfer requester cannot approve their own transfer");
        }
        transfer.setApprovedBy(approver);
        transfer.setApprovedAt(LocalDateTime.now());
        transfer.changeStatus(TransferStatus.VALIDATED, "High-value transfer approved by " + approver);
        return TransferResponse.from(transfer);
    }

    @Override
    @Transactional
    public TransferResponse cancel(Long id, String reason) {
        Transfer transfer = getOrThrow(id);
        if (transfer.getStatus() != TransferStatus.PENDING && transfer.getStatus() != TransferStatus.VALIDATED) {
            throw new BusinessException("Only a PENDING or VALIDATED transfer can be cancelled (current status: " + transfer.getStatus() + ")");
        }
        transfer.changeStatus(TransferStatus.CANCELLED, reason == null || reason.isBlank() ? "Cancelled by the client" : reason);
        return TransferResponse.from(transfer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ValidationResponse> getValidations(Long id) {
        getOrThrow(id);
        return validationRepository.findByTransferIdOrderByValidatedAtAsc(id).stream()
                .map(ValidationResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getHistory(Long id) {
        getOrThrow(id);
        return historyRepository.findByTransferIdOrderByChangeDateAsc(id).stream()
                .map(StatusHistoryResponse::from).toList();
    }

    // ================================================================ helpers

    private Transfer getOrThrow(Long id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer " + id + " not found"));
    }

    private boolean record(Transfer transfer, ValidationType type, boolean passed, String reason) {
        transfer.addValidation(TransferValidation.builder()
                .checkType(type)
                .passed(passed)
                .reason(reason)
                .validatedAt(LocalDateTime.now())
                .build());
        return passed;
    }

    private String accountProblem(String label, Long accountId, Optional<AccountDto> account) {
        if (account.isEmpty()) return label + " account " + accountId + " not found";
        if (!"ACTIVE".equalsIgnoreCase(account.get().status())) {
            return label + " account " + accountId + " is " + account.get().status();
        }
        return null;
    }

    private String generateReference() {
        String ref;
        do {
            ref = "TRF-" + LocalDateTime.now().format(REF_FORMAT) + "-" + ThreadLocalRandom.current().nextInt(1000, 10000);
        } while (transferRepository.findByReference(ref).isPresent());
        return ref;
    }

    private Long resolveTargetAccountId(TransferRequest request) {
        String accountNumber = request.targetAccountNumber();
        if (accountNumber != null && !accountNumber.isBlank()) {
            String normalized = accountNumber.replaceAll("\\s+", "").toUpperCase();
            return bankAccount.findAccountByNumber(normalized)
                    .map(AccountDto::id)
                    .orElseThrow(() -> new BusinessException("Recipient account number was not found"));
        }
        if (request.targetAccountId() != null) return request.targetAccountId();
        throw new BusinessException("Enter the recipient's bank account number");
    }
}
