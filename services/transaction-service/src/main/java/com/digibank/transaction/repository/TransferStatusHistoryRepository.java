package com.digibank.transaction.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.digibank.transaction.domain.model.TransferStatusHistory;

import java.util.List;

public interface TransferStatusHistoryRepository extends JpaRepository<TransferStatusHistory, Long> {

    List<TransferStatusHistory> findByTransferIdOrderByChangeDateAsc(Long transferId);
}
