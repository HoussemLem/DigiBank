package tn.esprit.bankaccount.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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

    Optional<FundsReservation> findByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from FundsReservation r where r.reference = :reference")
    Optional<FundsReservation> findByReferenceForUpdate(@Param("reference") String reference);

    Page<FundsReservation> findByAccountId(Long accountId, Pageable pageable);

    List<FundsReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, Instant instant);
}
