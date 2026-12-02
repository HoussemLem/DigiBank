package com.digibank.loancredit.kafka.events;

import java.time.LocalDateTime;

public class KycVerifiedEvent {

    private String eventId;
    private Long userId;
    private String status;
    private LocalDateTime verifiedAt;

    public KycVerifiedEvent() {
    }

    public KycVerifiedEvent(String eventId, Long userId, String status, LocalDateTime verifiedAt) {
        this.eventId = eventId;
        this.userId = userId;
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
