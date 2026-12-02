package com.digibank.loancredit.client;

public class KycStatusResponse {

    private Long userId;
    private String status;
    private boolean verified;
    private String riskLevel;

    public KycStatusResponse() {
    }

    public KycStatusResponse(Long userId, String status, boolean verified, String riskLevel) {
        this.userId = userId;
        this.status = status;
        this.verified = verified;
        this.riskLevel = riskLevel;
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

    public boolean isVerified() {
        return verified;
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
