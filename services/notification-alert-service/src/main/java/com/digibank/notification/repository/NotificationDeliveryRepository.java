package com.digibank.notification.repository;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.model.NotificationDelivery;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {

    @Query("SELECT d FROM NotificationDelivery d WHERE d.notification.id = :notificationId ORDER BY d.channel")
    List<NotificationDelivery> findByNotificationId(@Param("notificationId") UUID notificationId);

    @Query("SELECT d.id FROM NotificationDelivery d WHERE d.status = :status AND d.nextRetryAt <= :now ORDER BY d.nextRetryAt")
    List<UUID> findDueIds(@Param("status") DeliveryStatus status, @Param("now") LocalDateTime now, Pageable pageable);

    /** Locks the delivery (and its notification) so one delivery is never sent twice in parallel. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM NotificationDelivery d JOIN FETCH d.notification WHERE d.id = :id")
    Optional<NotificationDelivery> findByIdForUpdate(@Param("id") UUID id);

    List<NotificationDelivery> findByStatus(DeliveryStatus status);

    long countByStatus(DeliveryStatus status);
}
