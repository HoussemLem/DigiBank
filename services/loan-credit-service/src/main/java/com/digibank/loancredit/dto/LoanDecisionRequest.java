package com.digibank.loancredit.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LoanDecisionRequest {

    @NotNull(message = "Decision approval flag is required")
    private Boolean approved;

    @Size(max = 500, message = "Comment must not exceed 500 characters")
    private String comment;

    public LoanDecisionRequest() {
    }

    public LoanDecisionRequest(Boolean approved, String comment) {
        this.approved = approved;
        this.comment = comment;
    }

    public Boolean getApproved() {
        return approved;
    }

    public void setApproved(Boolean approved) {
        this.approved = approved;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
