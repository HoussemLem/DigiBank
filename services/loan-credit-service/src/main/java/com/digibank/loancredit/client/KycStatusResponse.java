package com.digibank.loancredit.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;

@JsonIgnoreProperties(ignoreUnknown = true)
public class KycStatusResponse {

    private Long userId;
    private String rawUserId;
    private String status;
    private boolean verified;
    private String riskLevel;

    public KycStatusResponse() {
    }

    public KycStatusResponse(Long userId, String status, boolean verified, String riskLevel) {
        this.userId = userId;
        this.rawUserId = userId != null ? userId.toString() : null;
        this.status = status;
        this.verified = verified;
        this.riskLevel = riskLevel;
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

    public boolean isVerified() {
        return verified || "VERIFIED".equalsIgnoreCase(status);
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }
}
