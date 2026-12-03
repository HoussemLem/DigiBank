package com.digibank.notification.repository;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {

    Optional<NotificationTemplate> findByCodeAndChannelAndLanguageAndActiveTrue(String code, NotificationChannel channel,
                                                                                 String language);

    List<NotificationTemplate> findByCodeAndActiveTrue(String code);

    List<NotificationTemplate> findByCode(String code);

    boolean existsByCodeAndChannelAndLanguage(String code, NotificationChannel channel, String language);

    Page<NotificationTemplate> findByNotificationType(NotificationType notificationType, Pageable pageable);

    Page<NotificationTemplate> findByActive(boolean active, Pageable pageable);
}
