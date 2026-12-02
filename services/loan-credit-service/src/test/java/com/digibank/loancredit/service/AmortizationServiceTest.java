package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.AmortizationScheduleItem;
import com.digibank.loancredit.dto.LoanSimulationResponse;
import com.digibank.loancredit.dto.SimulateLoanRequest;
import com.digibank.loancredit.exception.BusinessValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AmortizationServiceTest {

    private AmortizationService amortizationService;

    @BeforeEach
    void setUp() {
        amortizationService = new AmortizationService();
    }

    @Test
    @DisplayName("Calculate monthly payment with 0% interest rate")
    void testZeroInterestRateCalculation() {
        BigDecimal principal = new BigDecimal("12000.00");
        BigDecimal rate = BigDecimal.ZERO;
        int durationMonths = 12;

        BigDecimal monthly = amortizationService.calculateMonthlyPayment(principal, rate, durationMonths);
        assertEquals(new BigDecimal("1000.00"), monthly);
    }

    @Test
    @DisplayName("Calculate monthly payment with standard 5% interest rate")
    void testStandardInterestCalculation() {
        BigDecimal principal = new BigDecimal("10000.00");
        BigDecimal rate = new BigDecimal("5.00");
        int durationMonths = 12;

        BigDecimal monthly = amortizationService.calculateMonthlyPayment(principal, rate, durationMonths);
        // Standard amortization formula for 10000 at 5% over 12 months is ~856.07
        assertNotNull(monthly);
        assertTrue(monthly.compareTo(new BigDecimal("850.00")) > 0);
        assertTrue(monthly.compareTo(new BigDecimal("860.00")) < 0);
    }

    @Test
    @DisplayName("Generate amortization schedule covers entire principal with zero final balance")
    void testScheduleIntegrity() {
        BigDecimal principal = new BigDecimal("5000.00");
        BigDecimal rate = new BigDecimal("6.50");
        int durationMonths = 24;
        LocalDate start = LocalDate.of(2026, 1, 1);

        List<AmortizationScheduleItem> schedule = amortizationService.generateSchedule(principal, rate, durationMonths, start);
        assertEquals(durationMonths, schedule.size());

        BigDecimal sumPrincipal = BigDecimal.ZERO;
        for (AmortizationScheduleItem item : schedule) {
            sumPrincipal = sumPrincipal.add(item.getPrincipalPart());
        }

        // Sum of all principal parts must exactly equal initial principal
        assertEquals(principal, sumPrincipal);

        // Final remaining balance must be zero
        assertEquals(new BigDecimal("0.00"), schedule.get(durationMonths - 1).getRemainingBalance());
    }

    @Test
    @DisplayName("Simulation should validate product bounds")
    void testSimulationValidation() {
        LoanProduct product = new LoanProduct("PERSO", "Personal Loan", new BigDecimal("5.0"),
                new BigDecimal("1000"), new BigDecimal("10000"), 6, 36, true);

        // Out of bounds amount
        SimulateLoanRequest tooHigh = new SimulateLoanRequest(1L, new BigDecimal("20000"), 12);
        assertThrows(BusinessValidationException.class, () -> amortizationService.simulate(product, tooHigh));

        // In bounds simulation
        SimulateLoanRequest valid = new SimulateLoanRequest(1L, new BigDecimal("5000"), 12);
        LoanSimulationResponse sim = amortizationService.simulate(product, valid);
        assertNotNull(sim);
        assertEquals(12, sim.getSchedule().size());
        assertTrue(sim.getTotalPayment().compareTo(new BigDecimal("5000")) > 0);
        assertTrue(sim.getTotalInterest().compareTo(BigDecimal.ZERO) > 0);
    }
}
