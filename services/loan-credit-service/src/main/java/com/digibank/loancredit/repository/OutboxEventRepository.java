package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.enums.OutboxStatus;
import com.digibank.loancredit.domain.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus status);

    Optional<OutboxEvent> findByIdempotencyKey(String idempotencyKey);
}
