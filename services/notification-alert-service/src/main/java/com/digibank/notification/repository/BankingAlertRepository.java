package com.digibank.notification.repository;

import com.digibank.notification.domain.enums.AlertSeverity;
import com.digibank.notification.domain.enums.AlertStatus;
import com.digibank.notification.domain.model.BankingAlert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface BankingAlertRepository extends JpaRepository<BankingAlert, UUID> {
    Optional<BankingAlert> findBySourceEventId(String sourceEventId);
    Page<BankingAlert> findByStatusOrderByCreatedAtDesc(AlertStatus status, Pageable pageable);
    Page<BankingAlert> findBySeverityOrderByCreatedAtDesc(AlertSeverity severity, Pageable pageable);
    Page<BankingAlert> findByStatusAndSeverityOrderByCreatedAtDesc(AlertStatus status, AlertSeverity severity, Pageable pageable);
    Page<BankingAlert> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(AlertStatus status);
    long countBySeverity(AlertSeverity severity);
    List<BankingAlert> findByStatusInAndCreatedAtBefore(List<AlertStatus> statuses, LocalDateTime createdBefore);
}
