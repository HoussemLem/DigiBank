package com.digibank.notification.repository;

import com.digibank.notification.domain.enums.NotificationStatus;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByIdempotencyKey(String idempotencyKey);

    Page<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<Notification> findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<Notification> findByUserIdAndTypeOrderByCreatedAtDesc(UUID userId, NotificationType type, Pageable pageable);

    Page<Notification> findByUserIdInOrderByCreatedAtDesc(Collection<UUID> userIds, Pageable pageable);
    Page<Notification> findByUserIdInAndReadAtIsNullOrderByCreatedAtDesc(Collection<UUID> userIds, Pageable pageable);
    Page<Notification> findByUserIdInAndTypeOrderByCreatedAtDesc(Collection<UUID> userIds, NotificationType type, Pageable pageable);

    Page<Notification> findByStatusOrderByCreatedAtDesc(NotificationStatus status, Pageable pageable);

    Page<Notification> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, NotificationStatus status, Pageable pageable);

    Page<Notification> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByUserIdAndReadAtIsNull(UUID userId);
    long countByUserIdInAndReadAtIsNull(Collection<UUID> userIds);

    long countByStatus(NotificationStatus status);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Notification n SET n.readAt = :readAt WHERE n.userId IN :userIds AND n.readAt IS NULL")
    int markAllAsRead(@Param("userIds") Collection<UUID> userIds, @Param("readAt") LocalDateTime readAt);
}
