package com.digibank.notification.service;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationStatus;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.dto.NotificationDeliveryResponse;
import com.digibank.notification.dto.NotificationResponse;
import com.digibank.notification.dto.UpdateNotificationRequest;
import com.digibank.notification.exception.ResourceNotFoundException;
import com.digibank.notification.exception.UnauthorizedOperationException;
import com.digibank.notification.repository.NotificationDeliveryRepository;
import com.digibank.notification.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Reading and managing notifications that already exist (creation goes through NotificationOrchestrator). */
@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryRepository deliveryRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationDeliveryRepository deliveryRepository) {
        this.notificationRepository = notificationRepository;
        this.deliveryRepository = deliveryRepository;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(UUID userId, boolean unreadOnly, NotificationType type,
                                                         Pageable pageable) {
        return getMyNotifications(Set.of(userId), unreadOnly, type, pageable);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(Set<UUID> userIds, boolean unreadOnly, NotificationType type,
                                                         Pageable pageable) {
        Page<Notification> page;
        if (unreadOnly) {
            page = notificationRepository.findByUserIdInAndReadAtIsNullOrderByCreatedAtDesc(userIds, pageable);
        } else if (type != null) {
            page = notificationRepository.findByUserIdInAndTypeOrderByCreatedAtDesc(userIds, type, pageable);
        } else {
            page = notificationRepository.findByUserIdInOrderByCreatedAtDesc(userIds, pageable);
        }
        return page.map(NotificationResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getAllNotifications(UUID userId, NotificationStatus status, Pageable pageable) {
        Page<Notification> page;
        if (userId != null && status != null) {
            page = notificationRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable);
        } else if (userId != null) {
            page = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        } else if (status != null) {
            page = notificationRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        } else {
            page = notificationRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        return page.map(NotificationResponse::new);
    }

    @Transactional(readOnly = true)
    public NotificationResponse getNotification(UUID id, UUID currentUserId, boolean isStaff) {
        return getNotification(id, Set.of(currentUserId), isStaff);
    }

    @Transactional(readOnly = true)
    public NotificationResponse getNotification(UUID id, Set<UUID> currentUserIds, boolean isStaff) {
        return new NotificationResponse(getVisibleNotification(id, currentUserIds, isStaff));
    }

    @Transactional(readOnly = true)
    public List<NotificationDeliveryResponse> getDeliveries(UUID id, UUID currentUserId, boolean isStaff) {
        return getDeliveries(id, Set.of(currentUserId), isStaff);
    }

    @Transactional(readOnly = true)
    public List<NotificationDeliveryResponse> getDeliveries(UUID id, Set<UUID> currentUserIds, boolean isStaff) {
        getVisibleNotification(id, currentUserIds, isStaff);
        return deliveryRepository.findByNotificationId(id).stream()
                .map(NotificationDeliveryResponse::new)
                .toList();
    }

    public NotificationResponse markAsRead(UUID id, UUID currentUserId) {
        return markAsRead(id, Set.of(currentUserId));
    }

    public NotificationResponse markAsRead(UUID id, Set<UUID> currentUserIds) {
        Notification notification = getOwnNotification(id, currentUserIds);
        notification.markAsRead();
        return new NotificationResponse(notificationRepository.save(notification));
    }

    public NotificationResponse markAsUnread(UUID id, UUID currentUserId) {
        return markAsUnread(id, Set.of(currentUserId));
    }

    public NotificationResponse markAsUnread(UUID id, Set<UUID> currentUserIds) {
        Notification notification = getOwnNotification(id, currentUserIds);
        notification.markAsUnread();
        return new NotificationResponse(notificationRepository.save(notification));
    }

    public int markAllAsRead(UUID userId) {
        return markAllAsRead(Set.of(userId));
    }

    public int markAllAsRead(Set<UUID> userIds) {
        return notificationRepository.markAllAsRead(userIds, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public long countUnread(UUID userId) {
        return countUnread(Set.of(userId));
    }

    @Transactional(readOnly = true)
    public long countUnread(Set<UUID> userIds) {
        return notificationRepository.countByUserIdInAndReadAtIsNull(userIds);
    }

    /** Administrative correction of a notification text; deliveries already sent are not re-sent. */
    public NotificationResponse updateNotification(UUID id, UpdateNotificationRequest request) {
        Notification notification = getNotificationEntity(id);
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        if (request.getPriority() != null) {
            notification.setPriority(request.getPriority());
        }
        return new NotificationResponse(notificationRepository.save(notification));
    }

    /** The owner can remove a notification from their inbox; an administrator can remove any. */
    public void deleteNotification(UUID id, UUID currentUserId, boolean isAdmin) {
        deleteNotification(id, Set.of(currentUserId), isAdmin);
    }

    public void deleteNotification(UUID id, Set<UUID> currentUserIds, boolean isAdmin) {
        Notification notification = getNotificationEntity(id);
        if (!isAdmin && !currentUserIds.contains(notification.getUserId())) {
            throw new UnauthorizedOperationException("You can only delete your own notifications.");
        }
        notificationRepository.delete(notification);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStatistics() {
        Map<String, Long> byNotificationStatus = new LinkedHashMap<>();
        for (NotificationStatus s : NotificationStatus.values()) {
            byNotificationStatus.put(s.name(), notificationRepository.countByStatus(s));
        }
        Map<String, Long> byDeliveryStatus = new LinkedHashMap<>();
        for (DeliveryStatus s : DeliveryStatus.values()) {
            byDeliveryStatus.put(s.name(), deliveryRepository.countByStatus(s));
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalNotifications", notificationRepository.count());
        stats.put("notificationsByStatus", byNotificationStatus);
        stats.put("deliveriesByStatus", byDeliveryStatus);
        return stats;
    }

    @Transactional(readOnly = true)
    public Notification getNotificationEntity(UUID id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
    }

    private Notification getVisibleNotification(UUID id, Set<UUID> currentUserIds, boolean isStaff) {
        Notification notification = getNotificationEntity(id);
        if (!isStaff && !currentUserIds.contains(notification.getUserId())) {
            throw new UnauthorizedOperationException("You can only access your own notifications.");
        }
        return notification;
    }

    private Notification getOwnNotification(UUID id, Set<UUID> currentUserIds) {
        Notification notification = getNotificationEntity(id);
        if (!currentUserIds.contains(notification.getUserId())) {
            throw new UnauthorizedOperationException("Only the recipient can change the read state of a notification.");
        }
        return notification;
    }
}
