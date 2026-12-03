package com.digibank.transaction.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.digibank.transaction.domain.model.TransferValidation;

import java.util.List;

public interface TransferValidationRepository extends JpaRepository<TransferValidation, Long> {

    List<TransferValidation> findByTransferIdOrderByValidatedAtAsc(Long transferId);
}
