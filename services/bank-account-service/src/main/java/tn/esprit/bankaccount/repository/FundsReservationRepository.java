package tn.esprit.bankaccount.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import tn.esprit.bankaccount.entity.FundsReservation;
import tn.esprit.bankaccount.enums.ReservationStatus;

public interface FundsReservationRepository extends JpaRepository<FundsReservation, Long> {

    @Query("select coalesce(sum(r.amount), 0) from FundsReservation r where r.account.id = :accountId and r.status = :status")
    BigDecimal sumByAccountAndStatus(@Param("accountId") Long accountId, @Param("status") ReservationStatus status);

    Optional<FundsReservation> findByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from FundsReservation r where r.reference = :reference")
    Optional<FundsReservation> findByReferenceForUpdate(@Param("reference") String reference);

    Page<FundsReservation> findByAccountId(Long accountId, Pageable pageable);

    List<FundsReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, Instant instant);
}
