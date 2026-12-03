package com.digibank.notification.service;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationPreference;
import com.digibank.notification.dto.EffectivePreferenceResponse;
import com.digibank.notification.dto.NotificationPreferenceResponse;
import com.digibank.notification.dto.PreferenceRequest;
import com.digibank.notification.exception.ResourceNotFoundException;
import com.digibank.notification.exception.UnauthorizedOperationException;
import com.digibank.notification.repository.NotificationPreferenceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * User notification settings. Without a saved preference, a channel follows the default
 * (notification.preferences.default-channels). CRITICAL notifications ignore opt-outs.
 */
@Service
@Transactional
public class PreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final Set<NotificationChannel> defaultChannels;

    public PreferenceService(NotificationPreferenceRepository preferenceRepository,
                             @Value("${notification.preferences.default-channels:IN_APP,EMAIL}")
                             List<NotificationChannel> defaultChannels) {
        this.preferenceRepository = preferenceRepository;
        this.defaultChannels = defaultChannels == null || defaultChannels.isEmpty()
                ? EnumSet.of(NotificationChannel.IN_APP)
                : EnumSet.copyOf(defaultChannels);
    }

    /** Creates the preference, or updates it when the (user, type, channel) row already exists. */
    public NotificationPreferenceResponse savePreference(UUID userId, PreferenceRequest request) {
        NotificationPreference preference = preferenceRepository
                .findByUserIdAndNotificationTypeAndChannel(userId, request.getNotificationType(), request.getChannel())
                .map(existing -> {
                    existing.updatePreference(request.getEnabled());
                    return existing;
                })
                .orElseGet(() -> new NotificationPreference(userId, request.getNotificationType(),
                        request.getChannel(), request.getEnabled()));
        return new NotificationPreferenceResponse(preferenceRepository.save(preference));
    }

    public boolean exists(UUID userId, NotificationType type, NotificationChannel channel) {
        return preferenceRepository.existsByUserIdAndNotificationTypeAndChannel(userId, type, channel);
    }

    public NotificationPreferenceResponse updatePreference(UUID id, UUID currentUserId, boolean isAdmin, boolean enabled) {
        NotificationPreference preference = getOwnedPreference(id, currentUserId, isAdmin);
        preference.updatePreference(enabled);
        return new NotificationPreferenceResponse(preferenceRepository.save(preference));
    }

    public NotificationPreferenceResponse enablePreference(UUID id, UUID currentUserId, boolean isAdmin) {
        return updatePreference(id, currentUserId, isAdmin, true);
    }

    public NotificationPreferenceResponse disablePreference(UUID id, UUID currentUserId, boolean isAdmin) {
        return updatePreference(id, currentUserId, isAdmin, false);
    }

    /** Deleting a preference puts the channel back on its default behaviour. */
    public void deletePreference(UUID id, UUID currentUserId, boolean isAdmin) {
        preferenceRepository.delete(getOwnedPreference(id, currentUserId, isAdmin));
    }

    @Transactional(readOnly = true)
    public NotificationPreferenceResponse getPreference(UUID id, UUID currentUserId, boolean isAdmin) {
        return new NotificationPreferenceResponse(getOwnedPreference(id, currentUserId, isAdmin));
    }

    @Transactional(readOnly = true)
    public List<NotificationPreferenceResponse> getUserPreferences(UUID userId) {
        return preferenceRepository.findByUserIdOrderByNotificationTypeAscChannelAsc(userId).stream()
                .map(NotificationPreferenceResponse::new)
                .toList();
    }

    /** Full type x channel matrix with the value really applied (for the settings screen). */
    @Transactional(readOnly = true)
    public List<EffectivePreferenceResponse> getEffectivePreferences(UUID userId) {
        Map<NotificationType, Map<NotificationChannel, NotificationPreference>> saved = new EnumMap<>(NotificationType.class);
        for (NotificationPreference p : preferenceRepository.findByUserIdOrderByNotificationTypeAscChannelAsc(userId)) {
            saved.computeIfAbsent(p.getNotificationType(), t -> new EnumMap<>(NotificationChannel.class))
                    .put(p.getChannel(), p);
        }
        List<EffectivePreferenceResponse> matrix = new ArrayList<>();
        for (NotificationType type : NotificationType.values()) {
            for (NotificationChannel channel : NotificationChannel.values()) {
                NotificationPreference p = saved.getOrDefault(type, Map.of()).get(channel);
                boolean enabled = p != null ? p.isEnabled() : defaultChannels.contains(channel);
                matrix.add(new EffectivePreferenceResponse(type, channel, enabled, p != null, p != null ? p.getId() : null));
            }
        }
        return matrix;
    }

    /**
     * Channels on which a notification must be sent.
     * CRITICAL priority: every channel (security / fraud alerts cannot be muted).
     * Otherwise: saved preference if any, else the default channels.
     */
    @Transactional(readOnly = true)
    public Set<NotificationChannel> resolveChannels(UUID userId, NotificationType type, NotificationPriority priority) {
        if (priority == NotificationPriority.CRITICAL) {
            return EnumSet.allOf(NotificationChannel.class);
        }
        Map<NotificationChannel, Boolean> explicit = new EnumMap<>(NotificationChannel.class);
        for (NotificationPreference p : preferenceRepository.findByUserIdAndNotificationType(userId, type)) {
            explicit.put(p.getChannel(), p.isEnabled());
        }
        Set<NotificationChannel> channels = EnumSet.noneOf(NotificationChannel.class);
        for (NotificationChannel channel : NotificationChannel.values()) {
            if (explicit.getOrDefault(channel, defaultChannels.contains(channel))) {
                channels.add(channel);
            }
        }
        return channels;
    }

    private NotificationPreference getOwnedPreference(UUID id, UUID currentUserId, boolean isAdmin) {
        NotificationPreference preference = preferenceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification preference not found with id: " + id));
        if (!isAdmin && !preference.getUserId().equals(currentUserId)) {
            throw new UnauthorizedOperationException("You can only manage your own notification preferences.");
        }
        return preference;
    }
}
