package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.domain.model.LoanApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    List<LoanApplication> findByApplicantId(Long applicantId);

    Page<LoanApplication> findByApplicantId(Long applicantId, Pageable pageable);

    List<LoanApplication> findByStatus(ApplicationStatus status);

    Page<LoanApplication> findByStatus(ApplicationStatus status, Pageable pageable);

    List<LoanApplication> findByProductId(Long productId);

    long countByApplicantIdAndStatus(Long applicantId, ApplicationStatus status);
}
