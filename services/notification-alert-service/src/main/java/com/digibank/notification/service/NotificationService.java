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
        Page<Notification> page;
        if (unreadOnly) {
            page = notificationRepository.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(userId, pageable);
        } else if (type != null) {
            page = notificationRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type, pageable);
        } else {
            page = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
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
        return new NotificationResponse(getVisibleNotification(id, currentUserId, isStaff));
    }

    @Transactional(readOnly = true)
    public List<NotificationDeliveryResponse> getDeliveries(UUID id, UUID currentUserId, boolean isStaff) {
        getVisibleNotification(id, currentUserId, isStaff);
        return deliveryRepository.findByNotificationId(id).stream()
                .map(NotificationDeliveryResponse::new)
                .toList();
    }

    public NotificationResponse markAsRead(UUID id, UUID currentUserId) {
        Notification notification = getOwnNotification(id, currentUserId);
        notification.markAsRead();
        return new NotificationResponse(notificationRepository.save(notification));
    }

    public NotificationResponse markAsUnread(UUID id, UUID currentUserId) {
        Notification notification = getOwnNotification(id, currentUserId);
        notification.markAsUnread();
        return new NotificationResponse(notificationRepository.save(notification));
    }

    public int markAllAsRead(UUID userId) {
        return notificationRepository.markAllAsRead(userId, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public long countUnread(UUID userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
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
        Notification notification = getNotificationEntity(id);
        if (!isAdmin && !notification.getUserId().equals(currentUserId)) {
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

    private Notification getVisibleNotification(UUID id, UUID currentUserId, boolean isStaff) {
        Notification notification = getNotificationEntity(id);
        if (!isStaff && !notification.getUserId().equals(currentUserId)) {
            throw new UnauthorizedOperationException("You can only access your own notifications.");
        }
        return notification;
    }

    private Notification getOwnNotification(UUID id, UUID currentUserId) {
        Notification notification = getNotificationEntity(id);
        if (!notification.getUserId().equals(currentUserId)) {
            throw new UnauthorizedOperationException("Only the recipient can change the read state of a notification.");
        }
        return notification;
    }
}
