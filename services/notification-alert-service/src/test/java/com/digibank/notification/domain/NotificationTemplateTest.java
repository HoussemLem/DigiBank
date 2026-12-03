package com.digibank.notification.domain;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationTemplate;
import com.digibank.notification.domain.model.RenderedMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NotificationTemplateTest {

    private NotificationTemplate template() {
        return new NotificationTemplate("PAYMENT_SUCCESS", NotificationType.PAYMENT, NotificationChannel.IN_APP,
                "Paiement de {{amount}}", "Paiement de {{ amount }} chez {{merchant}} ({{unknown}})", "fr", true);
    }

    @Test
    @DisplayName("render() replaces placeholders and leaves unknown ones untouched")
    void renderReplacesPlaceholders() {
        RenderedMessage m = template().render(Map.of("amount", "120.50", "merchant", "Monoprix"));
        assertEquals("Paiement de 120.50", m.subject());
        assertEquals("Paiement de 120.50 chez Monoprix ({{unknown}})", m.body());
    }

    @Test
    @DisplayName("render() is safe with $ and backslashes in values")
    void renderHandlesSpecialCharacters() {
        RenderedMessage m = template().render(Map.of("amount", "$100\\x", "merchant", "A&B"));
        assertEquals("Paiement de $100\\x", m.subject());
    }

    @Test
    @DisplayName("updateContent() bumps the version only when the content changes")
    void versionMovesOnlyOnChange() {
        NotificationTemplate t = template();
        t.updateContent(t.getSubject(), t.getBody());
        assertEquals(1, t.getVersion());
        t.updateContent("New subject", t.getBody());
        assertEquals(2, t.getVersion());
    }

    @Test
    @DisplayName("activate() / deactivate()")
    void activation() {
        NotificationTemplate t = template();
        t.deactivate();
        assertFalse(t.isActive());
        t.activate();
        assertTrue(t.isActive());
    }
}
