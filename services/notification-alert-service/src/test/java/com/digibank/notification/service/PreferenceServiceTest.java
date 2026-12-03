package com.digibank.notification.service;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationPriority;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationPreference;
import com.digibank.notification.dto.PreferenceRequest;
import com.digibank.notification.exception.UnauthorizedOperationException;
import com.digibank.notification.repository.NotificationPreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PreferenceServiceTest {

    private final UUID userId = UUID.randomUUID();
    private NotificationPreferenceRepository repository;
    private PreferenceService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationPreferenceRepository.class);
        service = new PreferenceService(repository, List.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL));
        when(repository.save(any(NotificationPreference.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Without saved preference the default channels are used")
    void defaultsApply() {
        when(repository.findByUserIdAndNotificationType(userId, NotificationType.PAYMENT)).thenReturn(List.of());
        Set<NotificationChannel> channels = service.resolveChannels(userId, NotificationType.PAYMENT, NotificationPriority.MEDIUM);
        assertEquals(EnumSet.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL), channels);
    }

    @Test
    @DisplayName("Saved preferences override the defaults (opt-out EMAIL, opt-in SMS)")
    void explicitPreferencesWin() {
        when(repository.findByUserIdAndNotificationType(userId, NotificationType.PAYMENT)).thenReturn(List.of(
                new NotificationPreference(userId, NotificationType.PAYMENT, NotificationChannel.EMAIL, false),
                new NotificationPreference(userId, NotificationType.PAYMENT, NotificationChannel.SMS, true)));
        Set<NotificationChannel> channels = service.resolveChannels(userId, NotificationType.PAYMENT, NotificationPriority.HIGH);
        assertEquals(EnumSet.of(NotificationChannel.IN_APP, NotificationChannel.SMS), channels);
    }

    @Test
    @DisplayName("CRITICAL alerts go to every channel, even disabled ones")
    void criticalIgnoresOptOut() {
        Set<NotificationChannel> channels = service.resolveChannels(userId, NotificationType.FRAUD, NotificationPriority.CRITICAL);
        assertEquals(EnumSet.allOf(NotificationChannel.class), channels);
        verify(repository, never()).findByUserIdAndNotificationType(any(), any());
    }

    @Test
    @DisplayName("savePreference updates the existing row instead of creating a duplicate")
    void saveIsAnUpsert() {
        NotificationPreference existing = new NotificationPreference(userId, NotificationType.LOAN, NotificationChannel.SMS, true);
        when(repository.findByUserIdAndNotificationTypeAndChannel(userId, NotificationType.LOAN, NotificationChannel.SMS))
                .thenReturn(Optional.of(existing));

        var result = service.savePreference(userId, new PreferenceRequest(NotificationType.LOAN, NotificationChannel.SMS, false));

        assertFalse(result.isEnabled());
        verify(repository).save(existing);
    }

    @Test
    @DisplayName("Effective matrix covers every type x channel and flags saved values")
    void effectiveMatrix() {
        when(repository.findByUserIdOrderByNotificationTypeAscChannelAsc(userId)).thenReturn(List.of(
                new NotificationPreference(userId, NotificationType.LOAN, NotificationChannel.EMAIL, false)));
        var matrix = service.getEffectivePreferences(userId);
        assertEquals(NotificationType.values().length * NotificationChannel.values().length, matrix.size());
        var loanEmail = matrix.stream()
                .filter(c -> c.getNotificationType() == NotificationType.LOAN && c.getChannel() == NotificationChannel.EMAIL)
                .findFirst().orElseThrow();
        assertFalse(loanEmail.isEnabled());
        assertTrue(loanEmail.isExplicit());
    }

    @Test
    @DisplayName("A user cannot change someone else's preference")
    void ownershipIsChecked() {
        NotificationPreference other = new NotificationPreference(UUID.randomUUID(), NotificationType.LOAN,
                NotificationChannel.SMS, true);
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(other));
        assertThrows(UnauthorizedOperationException.class, () -> service.disablePreference(id, userId, false));
        assertDoesNotThrow(() -> service.disablePreference(id, userId, true));
    }
}
