package com.digibank.loancredit.kafka.events;

import java.time.LocalDateTime;

public class UserStatusChangedEvent {

    private String eventId;
    private Long userId;
    private String oldStatus;
    private String newStatus;
    private LocalDateTime changedAt;

    public UserStatusChangedEvent() {
    }

    public UserStatusChangedEvent(String eventId, Long userId, String oldStatus, String newStatus, LocalDateTime changedAt) {
        this.eventId = eventId;
        this.userId = userId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedAt = changedAt;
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

    public String getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(String oldStatus) {
        this.oldStatus = oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
