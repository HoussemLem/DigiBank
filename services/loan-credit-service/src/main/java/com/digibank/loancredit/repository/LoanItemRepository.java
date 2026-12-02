package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.LoanItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoanItemRepository extends JpaRepository<LoanItem, Long> {

    Optional<LoanItem> findByApplicationId(Long applicationId);

    Optional<LoanItem> findByContractNumber(String contractNumber);

    List<LoanItem> findByAccountId(Long accountId);

    Page<LoanItem> findByAccountId(Long accountId, Pageable pageable);

    List<LoanItem> findByStatus(LoanStatus status);

    long countByAccountIdAndStatus(Long accountId, LoanStatus status);
}
