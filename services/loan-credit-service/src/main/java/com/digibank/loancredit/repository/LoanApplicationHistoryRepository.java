package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.model.LoanApplicationHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoanApplicationHistoryRepository extends JpaRepository<LoanApplicationHistory, Long> {

    List<LoanApplicationHistory> findByApplicationIdOrderByChangedAtAsc(Long applicationId);

    List<LoanApplicationHistory> findByApplicationIdOrderByChangedAtDesc(Long applicationId);
}
