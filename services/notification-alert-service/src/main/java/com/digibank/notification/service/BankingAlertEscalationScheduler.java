package com.digibank.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BankingAlertEscalationScheduler {
    private static final Logger log = LoggerFactory.getLogger(BankingAlertEscalationScheduler.class);
    private final BankingAlertService alertService;

    @Value("${alerts.sla.open-minutes:15}")
    private int openSlaMinutes;
    @Value("${alerts.sla.acknowledged-minutes:60}")
    private int acknowledgedSlaMinutes;

    public BankingAlertEscalationScheduler(BankingAlertService alertService) {
        this.alertService = alertService;
    }

    @Scheduled(fixedDelayString = "${alerts.sla.poll-delay-ms:60000}")
    public void escalateOverdueCases() {
        int count = alertService.escalateOverdueCases(openSlaMinutes, acknowledgedSlaMinutes);
        if (count > 0) log.warn("Escalated {} unattended banking alert case(s)", count);
    }
}
