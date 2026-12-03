package com.digibank.notification.repository;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {

    List<NotificationPreference> findByUserIdOrderByNotificationTypeAscChannelAsc(UUID userId);

    List<NotificationPreference> findByUserIdAndNotificationType(UUID userId, NotificationType notificationType);

    Optional<NotificationPreference> findByUserIdAndNotificationTypeAndChannel(UUID userId,
                                                                               NotificationType notificationType,
                                                                               NotificationChannel channel);

    boolean existsByUserIdAndNotificationTypeAndChannel(UUID userId, NotificationType notificationType,
                                                        NotificationChannel channel);
}
