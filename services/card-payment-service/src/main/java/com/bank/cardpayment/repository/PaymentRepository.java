package com.bank.cardpayment.repository;

import com.bank.cardpayment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.bank.cardpayment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByCardId(Long cardId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.card.id = :cardId and p.status in :statuses and p.createdAt >= :from")
    BigDecimal sumSpendSince(@Param("cardId") Long cardId, @Param("statuses") List<PaymentStatus> statuses,
                             @Param("from") LocalDateTime from);

    long countByCardIdAndStatusAndCreatedAtAfter(Long cardId, PaymentStatus status, LocalDateTime after);
}
