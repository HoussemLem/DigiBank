package com.digibank.loancredit.kafka.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class KycVerifiedEvent {

    private String eventId;
    private Long userId;
    private String rawUserId;
    private String status;
    private LocalDateTime verifiedAt;

    public KycVerifiedEvent() {
    }

    public KycVerifiedEvent(String eventId, Long userId, String status, LocalDateTime verifiedAt) {
        this.eventId = eventId;
        this.userId = userId;
        this.rawUserId = userId != null ? userId.toString() : null;
        this.status = status;
        this.verifiedAt = verifiedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
        this.rawUserId = userId != null ? userId.toString() : null;
    }

    @JsonSetter("userId")
    public void setUserIdFromJson(Object value) {
        if (value == null) {
            this.userId = null;
            this.rawUserId = null;
            return;
        }
        this.rawUserId = value.toString();
        try {
            this.userId = Long.parseLong(this.rawUserId);
        } catch (NumberFormatException ignored) {
            this.userId = null;
        }
    }

    public String getRawUserId() {
        return rawUserId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }
}
