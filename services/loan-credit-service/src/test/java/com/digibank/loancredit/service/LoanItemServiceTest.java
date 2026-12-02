package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.Installment;
import com.digibank.loancredit.domain.model.LoanItem;
import com.digibank.loancredit.dto.LoanItemResponse;
import com.digibank.loancredit.dto.RegisterPaymentRequest;
import com.digibank.loancredit.exception.BusinessValidationException;
import com.digibank.loancredit.repository.InstallmentRepository;
import com.digibank.loancredit.repository.LoanItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoanItemServiceTest {

    private LoanItemRepository loanItemRepository;
    private InstallmentRepository installmentRepository;
    private LoanItemService loanItemService;

    @BeforeEach
    void setUp() {
        loanItemRepository = mock(LoanItemRepository.class);
        installmentRepository = mock(InstallmentRepository.class);
        loanItemService = new LoanItemService(loanItemRepository, installmentRepository);
    }

    @Test
    @DisplayName("Disburse activates loan item from PENDING_DISBURSEMENT")
    void testDisburseSuccess() {
        LoanItem item = new LoanItem(1L, 10L, 100L, "LOAN-2026-001",
                new BigDecimal("5000.00"), new BigDecimal("5.0"), LocalDate.now(), LocalDate.now().plusMonths(12));
        item.setId(10L);

        when(loanItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(loanItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoanItemResponse res = loanItemService.disburse(10L);
        assertEquals(LoanStatus.ACTIVE, res.getStatus());
    }

    @Test
    @DisplayName("Cancel disbursement sets status to DISBURSEMENT_FAILED")
    void testCancelDisbursement() {
        LoanItem item = new LoanItem(1L, 10L, 100L, "LOAN-2026-001",
                new BigDecimal("5000.00"), new BigDecimal("5.0"), LocalDate.now(), LocalDate.now().plusMonths(12));
        item.setId(10L);

        when(loanItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(loanItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoanItemResponse res = loanItemService.cancelDisbursement(10L, "Account credited failed");
        assertEquals(LoanStatus.DISBURSEMENT_FAILED, res.getStatus());
    }

    @Test
    @DisplayName("Register payment pays installment and decreases remaining balance")
    void testRegisterPayment() {
        LoanItem item = new LoanItem(1L, 10L, 100L, "LOAN-2026-001",
                new BigDecimal("1000.00"), new BigDecimal("0.0"), LocalDate.now(), LocalDate.now().plusMonths(2));
        item.setId(10L);
        item.setStatus(LoanStatus.ACTIVE);

        Installment inst1 = new Installment(item, 1, LocalDate.now().plusMonths(1), new BigDecimal("500.00"),
                new BigDecimal("500.00"), BigDecimal.ZERO);
        inst1.setId(101L);

        Installment inst2 = new Installment(item, 2, LocalDate.now().plusMonths(2), new BigDecimal("500.00"),
                new BigDecimal("500.00"), BigDecimal.ZERO);
        inst2.setId(102L);

        when(loanItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(loanItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(installmentRepository.findByLoanItemIdOrderByNumberAsc(10L)).thenReturn(List.of(inst1, inst2));

        // Pay first installment
        RegisterPaymentRequest req = new RegisterPaymentRequest(new BigDecimal("500.00"));
        LoanItemResponse res = loanItemService.registerPayment(10L, req);

        assertEquals(new BigDecimal("500.00"), res.getRemainingBalance());
        assertEquals(InstallmentStatus.PAID, inst1.getStatus());
        assertNotNull(inst1.getPaidAt());
        assertEquals(InstallmentStatus.PENDING, inst2.getStatus());

        // Pay second installment - full balance paid -> Loan automatically CLOSED
        RegisterPaymentRequest req2 = new RegisterPaymentRequest(new BigDecimal("500.00"));
        when(installmentRepository.findByLoanItemIdOrderByNumberAsc(10L)).thenReturn(List.of(inst1, inst2));

        LoanItemResponse res2 = loanItemService.registerPayment(10L, req2);
        assertEquals(0, res2.getRemainingBalance().compareTo(BigDecimal.ZERO));
        assertEquals(LoanStatus.CLOSED, res2.getStatus());
        assertEquals(InstallmentStatus.PAID, inst2.getStatus());
    }

    @Test
    @DisplayName("Cannot register payment on non-active loan")
    void testRegisterPaymentNonActive() {
        LoanItem item = new LoanItem(1L, 10L, 100L, "LOAN-2026-001",
                new BigDecimal("1000.00"), new BigDecimal("0.0"), LocalDate.now(), LocalDate.now().plusMonths(2));
        item.setId(10L);
        item.setStatus(LoanStatus.PENDING_DISBURSEMENT);

        when(loanItemRepository.findById(10L)).thenReturn(Optional.of(item));

        RegisterPaymentRequest req = new RegisterPaymentRequest(new BigDecimal("500.00"));
        assertThrows(BusinessValidationException.class, () -> loanItemService.registerPayment(10L, req));
    }
}
