package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.model.Installment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InstallmentRepository extends JpaRepository<Installment, Long> {

    List<Installment> findByLoanItemIdOrderByNumberAsc(Long loanItemId);

    List<Installment> findByLoanItemIdAndStatusOrderByNumberAsc(Long loanItemId, InstallmentStatus status);

    Optional<Installment> findFirstByLoanItemIdAndStatusInOrderByNumberAsc(Long loanItemId, List<InstallmentStatus> statuses);

    @Query("SELECT i FROM Installment i WHERE i.status = :status AND i.dueDate < :date")
    List<Installment> findOverdueInstallments(@Param("status") InstallmentStatus status, @Param("date") LocalDate date);

    @Query("SELECT COUNT(i) FROM Installment i WHERE i.loanItem.id = :loanItemId AND i.status = :status")
    long countByLoanItemIdAndStatus(@Param("loanItemId") Long loanItemId, @Param("status") InstallmentStatus status);
}
