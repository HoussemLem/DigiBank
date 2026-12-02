package com.digibank.loancredit.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class KycClientFallback implements KycClient {

    private static final Logger log = LoggerFactory.getLogger(KycClientFallback.class);

    @Value("${loan.kyc.fallback.verified:true}")
    private boolean defaultVerified;

    @Override
    public KycStatusResponse getKycStatus(Long userId) {
        log.warn("KYC service unavailable, invoking fallback for userId: {}. Default verified: {}", userId, defaultVerified);
        return new KycStatusResponse(userId, defaultVerified ? "VERIFIED" : "UNAVAILABLE", defaultVerified, "LOW");
    }
}
