package com.digibank.loancredit.dto;

import com.digibank.loancredit.domain.model.LoanDecision;
import java.time.LocalDateTime;

public class LoanDecisionResponse {

    private Long id;
    private Long applicationId;
    private Long agentId;
    private boolean approved;
    private String comment;
    private LocalDateTime decidedAt;

    public LoanDecisionResponse() {
    }

    public LoanDecisionResponse(LoanDecision decision) {
        this.id = decision.getId();
        this.applicationId = decision.getApplicationId();
        this.agentId = decision.getAgentId();
        this.approved = decision.isApproved();
        this.comment = decision.getComment();
        this.decidedAt = decision.getDecidedAt();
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

    public Long getAgentId() {
        return agentId;
    }

    public void setAgentId(Long agentId) {
        this.agentId = agentId;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }
}
