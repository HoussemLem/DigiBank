package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.model.Installment;
import com.digibank.loancredit.repository.InstallmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class LoanSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(LoanSchedulerService.class);

    private final InstallmentRepository installmentRepository;

    public LoanSchedulerService(InstallmentRepository installmentRepository) {
        this.installmentRepository = installmentRepository;
    }

    /**
     * Daily scheduled check for overdue installments.
     * Finds PENDING installments where dueDate < today and marks them as LATE.
     */
    @Scheduled(cron = "${loan.scheduler.late-check-cron:0 0 1 * * ?}")
    @Transactional
    public int detectLateInstallments() {
        LocalDate today = LocalDate.now();
        List<Installment> overdue = installmentRepository.findOverdueInstallments(InstallmentStatus.PENDING, today);
        if (overdue.isEmpty()) {
            log.debug("Late installment detection: no overdue installments found as of {}", today);
            return 0;
        }

        log.info("Late installment detection: found {} overdue installment(s) as of {}", overdue.size(), today);
        for (Installment inst : overdue) {
            inst.markLate();
        }
        installmentRepository.saveAll(overdue);
        return overdue.size();
    }
}
