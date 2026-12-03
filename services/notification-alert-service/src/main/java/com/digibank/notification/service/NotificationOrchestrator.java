package com.digibank.notification.service;

import com.digibank.notification.domain.enums.DeliveryStatus;
import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.model.Notification;
import com.digibank.notification.domain.model.NotificationDelivery;
import com.digibank.notification.domain.model.NotificationTemplate;
import com.digibank.notification.domain.model.RenderedMessage;
import com.digibank.notification.dto.CreateNotificationRequest;
import com.digibank.notification.dto.NotificationDeliveryResponse;
import com.digibank.notification.dto.NotificationResponse;
import com.digibank.notification.exception.BusinessValidationException;
import com.digibank.notification.exception.ResourceNotFoundException;
import com.digibank.notification.repository.NotificationDeliveryRepository;
import com.digibank.notification.repository.NotificationRepository;
import com.digibank.notification.sender.DeliveryException;
import com.digibank.notification.sender.NotificationSender;
import com.digibank.notification.sender.SendResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Creates notifications and sends them:
 * idempotency check -> template rendering -> channel routing (preferences) -> one delivery per channel
 * -> immediate sending -> retry with exponential backoff (scheduler) -> notification status aggregation.
 *
 * Each step runs in its own short transaction: providers are never called while the
 * notification is being created, and one failing channel never rolls back the others.
 */
@Service
public class NotificationOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(NotificationOrchestrator.class);
    private static final int MAX_TITLE = 200;
    private static final int MAX_MESSAGE = 2000;

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryRepository deliveryRepository;
    private final TemplateService templateService;
    private final PreferenceService preferenceService;
    private final Map<NotificationChannel, NotificationSender> senders = new EnumMap<>(NotificationChannel.class);
    private final TransactionTemplate transactionTemplate;
    private final int maxAttempts;
    private final Duration retryBaseDelay;
    private final int retryBatchSize;

    public NotificationOrchestrator(NotificationRepository notificationRepository,
                                    NotificationDeliveryRepository deliveryRepository,
                                    TemplateService templateService,
                                    PreferenceService preferenceService,
                                    List<NotificationSender> senderList,
                                    PlatformTransactionManager transactionManager,
                                    @Value("${notification.delivery.max-attempts:3}") int maxAttempts,
                                    @Value("${notification.delivery.retry-base-delay-seconds:30}") long retryBaseDelaySeconds,
                                    @Value("${notification.delivery.retry-batch-size:50}") int retryBatchSize) {
        this.notificationRepository = notificationRepository;
        this.deliveryRepository = deliveryRepository;
        this.templateService = templateService;
        this.preferenceService = preferenceService;
        for (NotificationSender sender : senderList) {
            this.senders.put(sender.channel(), sender);
        }
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.maxAttempts = Math.max(1, maxAttempts);
        this.retryBaseDelay = Duration.ofSeconds(Math.max(1, retryBaseDelaySeconds));
        this.retryBatchSize = Math.max(1, retryBatchSize);
    }

    /**
     * Entry point used by the REST API and the Kafka consumer.
     * The same (sourceService, sourceEventId) never creates two notifications: the existing one is returned.
     */
    public NotificationResponse createAndDispatch(CreateNotificationRequest request) {
        String idempotencyKey = buildIdempotencyKey(request);

        Optional<Notification> existing = notificationRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Duplicate notification request ignored (idempotencyKey={})", idempotencyKey);
            return new NotificationResponse(existing.get());
        }

        Notification created;
        try {
            created = transactionTemplate.execute(status -> createNotification(request, idempotencyKey));
        } catch (DataIntegrityViolationException e) {
            // Another consumer created it between our check and our insert.
            return notificationRepository.findByIdempotencyKey(idempotencyKey)
                    .map(NotificationResponse::new)
                    .orElseThrow(() -> e);
        }

        for (NotificationDelivery delivery : created.getDeliveries()) {
            processDelivery(delivery.getId());
        }
        return transactionTemplate.execute(status -> notificationRepository.findById(created.getId())
                .map(NotificationResponse::new)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + created.getId())));
    }

    /** Runs every due delivery: new ones that were not sent yet and failed ones whose retry time has come. */
    @Scheduled(fixedDelayString = "${notification.delivery.retry-poll-delay-ms:10000}")
    public int retryDueDeliveries() {
        List<UUID> due = deliveryRepository.findDueIds(DeliveryStatus.PENDING, LocalDateTime.now(),
                PageRequest.of(0, retryBatchSize));
        if (due.isEmpty()) {
            return 0;
        }
        log.info("Delivery retry: {} due delivery(ies)", due.size());
        int processed = 0;
        for (UUID deliveryId : due) {
            try {
                processDelivery(deliveryId);
                processed++;
            } catch (RuntimeException e) {
                log.error("Delivery {} could not be processed: {}", deliveryId, e.getMessage(), e);
            }
        }
        return processed;
    }

    /** One sending attempt for one delivery, in its own transaction, with the delivery row locked. */
    public void processDelivery(UUID deliveryId) {
        transactionTemplate.executeWithoutResult(status -> {
            NotificationDelivery delivery = deliveryRepository.findByIdForUpdate(deliveryId).orElse(null);
            if (delivery == null || !isDue(delivery)) {
                return;
            }
            Notification notification = delivery.getNotification();
            attempt(notification, delivery);
            notification.updateStatus();
        });
    }

    /** Administrator action: gives a FAILED delivery one more attempt and runs it now. */
    public NotificationDeliveryResponse requeueDelivery(UUID deliveryId) {
        transactionTemplate.executeWithoutResult(status -> {
            NotificationDelivery delivery = getDeliveryForUpdate(deliveryId);
            delivery.requeue();
            delivery.getNotification().updateStatus();
        });
        processDelivery(deliveryId);
        return getDelivery(deliveryId);
    }

    /** Delivery receipt from a provider (email opened by the mail server, SMS handset receipt...). */
    public NotificationDeliveryResponse confirmDelivery(UUID deliveryId) {
        transactionTemplate.executeWithoutResult(status -> {
            NotificationDelivery delivery = getDeliveryForUpdate(deliveryId);
            delivery.markAsDelivered();
            delivery.getNotification().updateStatus();
        });
        return getDelivery(deliveryId);
    }

    public NotificationDeliveryResponse getDelivery(UUID deliveryId) {
        return transactionTemplate.execute(status -> deliveryRepository.findById(deliveryId)
                .map(NotificationDeliveryResponse::new)
                .orElseThrow(() -> new ResourceNotFoundException("Notification delivery not found with id: " + deliveryId)));
    }

    // ------------------------------------------------------------------ internals

    private Notification createNotification(CreateNotificationRequest request, String idempotencyKey) {
        if (request.getUserId() == null || request.getType() == null) {
            throw new BusinessValidationException("INVALID_NOTIFICATION_REQUEST", "userId and type are required.");
        }
        String title = request.getTitle();
        String message = request.getMessage();
        UUID templateId = null;

        if (hasText(request.getTemplateCode())) {
            Optional<NotificationTemplate> template = templateService.resolve(
                    request.getTemplateCode(), NotificationChannel.IN_APP, request.getLanguage());
            if (template.isPresent()) {
                RenderedMessage rendered = template.get().render(request.getVariables());
                title = rendered.subject();
                message = rendered.body();
                templateId = template.get().getId();
            } else if (!hasText(title) || !hasText(message)) {
                throw new BusinessValidationException("TEMPLATE_NOT_FOUND",
                        "No active template found for code '" + request.getTemplateCode() + "'.");
            } else {
                log.warn("Template {} not found, using the title/message given in the request", request.getTemplateCode());
            }
        }
        if (!hasText(title) || !hasText(message)) {
            throw new BusinessValidationException("CONTENT_REQUIRED",
                    "Provide a templateCode, or both a title and a message.");
        }

        Notification notification = new Notification(
                request.getUserId(),
                truncate(title, MAX_TITLE),
                truncate(message, MAX_MESSAGE),
                request.getType(),
                request.getPriority(),
                request.getSourceService(),
                request.getSourceEventId(),
                idempotencyKey,
                templateId
        );

        Set<NotificationChannel> channels = preferenceService.resolveChannels(
                request.getUserId(), request.getType(), notification.getPriority());
        for (NotificationChannel channel : channels) {
            String recipient = recipientFor(channel, request);
            if (recipient == null) {
                log.debug("Channel {} skipped for user {}: no recipient address", channel, request.getUserId());
                continue;
            }
            notification.addDelivery(new NotificationDelivery(channel, recipient, maxAttempts));
        }
        notification.updateStatus();
        return notificationRepository.save(notification);
    }

    private void attempt(Notification notification, NotificationDelivery delivery) {
        delivery.send();
        NotificationSender sender = senders.get(delivery.getChannel());
        if (sender == null) {
            delivery.markAsFailed("No sender configured for channel " + delivery.getChannel());
            return;
        }
        try {
            SendResult result = sender.send(notification, delivery);
            delivery.markAsSent(result.providerMessageId());
            if (result.delivered()) {
                delivery.markAsDelivered();
            }
        } catch (DeliveryException e) {
            fail(delivery, e.getMessage(), e.isRetryable());
        } catch (RuntimeException e) {
            fail(delivery, e.getClass().getSimpleName() + ": " + e.getMessage(), true);
        }
    }

    private void fail(NotificationDelivery delivery, String error, boolean retryable) {
        delivery.markAsFailed(error);
        if (retryable && delivery.scheduleRetry(retryBaseDelay)) {
            log.warn("Delivery {} ({}) failed, attempt {}/{}, retry at {}: {}", delivery.getId(), delivery.getChannel(),
                    delivery.getAttemptsCount(), delivery.getMaxAttempts(), delivery.getNextRetryAt(), error);
        } else {
            log.error("Delivery {} ({}) failed permanently after {} attempt(s): {}", delivery.getId(),
                    delivery.getChannel(), delivery.getAttemptsCount(), error);
        }
    }

    private NotificationDelivery getDeliveryForUpdate(UUID deliveryId) {
        return deliveryRepository.findByIdForUpdate(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification delivery not found with id: " + deliveryId));
    }

    private static boolean isDue(NotificationDelivery delivery) {
        return delivery.getStatus() == DeliveryStatus.PENDING
                && delivery.getNextRetryAt() != null
                && !delivery.getNextRetryAt().isAfter(LocalDateTime.now());
    }

    static String buildIdempotencyKey(CreateNotificationRequest request) {
        if (hasText(request.getSourceService()) && hasText(request.getSourceEventId())) {
            return request.getSourceService().trim() + ":" + request.getSourceEventId().trim();
        }
        return "manual:" + UUID.randomUUID();
    }

    private static String recipientFor(NotificationChannel channel, CreateNotificationRequest request) {
        String value = switch (channel) {
            case IN_APP -> request.getUserId().toString();
            case EMAIL -> request.getEmail();
            case SMS -> request.getPhoneNumber();
            case PUSH -> request.getDeviceToken();
        };
        return hasText(value) ? value.trim() : null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 3) + "...";
    }
}
