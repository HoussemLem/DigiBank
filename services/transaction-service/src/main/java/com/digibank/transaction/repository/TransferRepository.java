package com.digibank.transaction.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.digibank.transaction.domain.model.Transfer;
import com.digibank.transaction.domain.enums.TransferStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

    Optional<Transfer> findByReference(String reference);
    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

    List<Transfer> findByClientIdOrderByCreatedAtDesc(String clientId);

    List<Transfer> findByStatusOrderByCreatedAtDesc(TransferStatus status);

    List<Transfer> findBySourceAccountIdOrTargetAccountIdOrderByCreatedAtDesc(Long sourceAccountId, Long targetAccountId);

    /** Total already transferred today from an account (used for the DAILY_LIMIT check). */
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transfer t
            WHERE t.sourceAccountId = :accountId
              AND t.status = :status
              AND t.createdAt >= :from
            """)
    BigDecimal sumByStatusSince(@Param("accountId") Long accountId,
                                @Param("status") TransferStatus status,
                                @Param("from") LocalDateTime from);
}
