package com.digibank.loancredit.dto;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.domain.model.LoanApplicationHistory;
import java.time.LocalDateTime;

public class LoanApplicationHistoryResponse {

    private Long id;
    private Long applicationId;
    private ApplicationStatus previousStatus;
    private ApplicationStatus newStatus;
    private String failedCriteria;
    private String message;
    private boolean canReapply;
    private String changedBy;
    private LocalDateTime changedAt;

    public LoanApplicationHistoryResponse() {
    }

    public LoanApplicationHistoryResponse(LoanApplicationHistory history) {
        this.id = history.getId();
        this.applicationId = history.getApplicationId();
        this.previousStatus = history.getPreviousStatus();
        this.newStatus = history.getNewStatus();
        this.failedCriteria = history.getFailedCriteria();
        this.message = history.getMessage();
        this.canReapply = history.isCanReapply();
        this.changedBy = history.getChangedBy();
        this.changedAt = history.getChangedAt();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public ApplicationStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(ApplicationStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public ApplicationStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ApplicationStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getFailedCriteria() {
        return failedCriteria;
    }

    public void setFailedCriteria(String failedCriteria) {
        this.failedCriteria = failedCriteria;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isCanReapply() {
        return canReapply;
    }

    public void setCanReapply(boolean canReapply) {
        this.canReapply = canReapply;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
