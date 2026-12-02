package com.digibank.loancredit.domain.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan_decisions")
public class LoanDecision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, unique = true)
    private Long applicationId;

    @Column(name = "agent_id", nullable = false)
    private Long agentId;

    @Column(name = "approved", nullable = false)
    private boolean approved;

    @Column(name = "comment", length = 500)
    private String comment;

    @Column(name = "decided_at", nullable = false)
    private LocalDateTime decidedAt;

    public LoanDecision() {
    }

    public LoanDecision(Long applicationId, Long agentId, boolean approved, String comment) {
        this.applicationId = applicationId;
        this.agentId = agentId;
        this.approved = approved;
        this.comment = comment;
        this.decidedAt = LocalDateTime.now();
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
