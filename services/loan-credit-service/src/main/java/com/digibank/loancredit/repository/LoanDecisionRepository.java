package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.model.LoanDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LoanDecisionRepository extends JpaRepository<LoanDecision, Long> {

    Optional<LoanDecision> findByApplicationId(Long applicationId);

    boolean existsByApplicationId(Long applicationId);
}
