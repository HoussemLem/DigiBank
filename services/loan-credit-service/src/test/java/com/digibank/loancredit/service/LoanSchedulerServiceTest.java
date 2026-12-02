package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.model.Installment;
import com.digibank.loancredit.domain.model.LoanItem;
import com.digibank.loancredit.repository.InstallmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LoanSchedulerServiceTest {

    private InstallmentRepository installmentRepository;
    private LoanSchedulerService schedulerService;

    @BeforeEach
    void setUp() {
        installmentRepository = mock(InstallmentRepository.class);
        schedulerService = new LoanSchedulerService(installmentRepository);
    }

    @Test
    @DisplayName("Detect late installments and marks them LATE")
    void testDetectLateInstallments() {
        LoanItem loan = new LoanItem();
        loan.setId(1L);

        Installment overdue1 = new Installment(loan, 1, LocalDate.now().minusDays(5), new BigDecimal("250.00"),
                new BigDecimal("200.00"), new BigDecimal("50.00"));
        Installment overdue2 = new Installment(loan, 2, LocalDate.now().minusDays(1), new BigDecimal("250.00"),
                new BigDecimal("200.00"), new BigDecimal("50.00"));

        when(installmentRepository.findOverdueInstallments(eq(InstallmentStatus.PENDING), any(LocalDate.class)))
                .thenReturn(List.of(overdue1, overdue2));

        int updated = schedulerService.detectLateInstallments();

        assertEquals(2, updated);
        assertEquals(InstallmentStatus.LATE, overdue1.getStatus());
        assertEquals(InstallmentStatus.LATE, overdue2.getStatus());
        verify(installmentRepository, times(1)).saveAll(any());
    }
}
