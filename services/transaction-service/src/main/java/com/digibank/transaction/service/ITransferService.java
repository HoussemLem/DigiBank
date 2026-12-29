package com.digibank.transaction.service;

import com.digibank.transaction.dto.*;
import com.digibank.transaction.domain.enums.TransferStatus;

import java.util.List;

public interface ITransferService {

    // ----- CRUD -----
    TransferResponse create(TransferRequest request);

    TransferResponse create(TransferRequest request, String idempotencyKey);

    List<TransferResponse> findAll(String clientId, TransferStatus status, Long accountId);

    TransferResponse findById(Long id);

    TransferResponse findByReference(String reference);

    TransferResponse update(Long id, TransferRequest request);

    void delete(Long id);

    // ----- Business actions -----
    TransferResponse validate(Long id);

    TransferResponse execute(Long id);

    TransferResponse approveHighValue(Long id, String approver);

    TransferResponse cancel(Long id, String reason);

    List<ValidationResponse> getValidations(Long id);

    List<StatusHistoryResponse> getHistory(Long id);
}
