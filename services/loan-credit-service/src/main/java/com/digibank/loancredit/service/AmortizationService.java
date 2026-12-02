package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.AmortizationScheduleItem;
import com.digibank.loancredit.dto.LoanSimulationResponse;
import com.digibank.loancredit.dto.SimulateLoanRequest;
import com.digibank.loancredit.exception.BusinessValidationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AmortizationService {

    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);
    private static final BigDecimal TWELVE_HUNDRED = new BigDecimal("1200");

    /**
     * Calculates the monthly fixed installment payment.
     * M = P * [r(1+r)^N] / [(1+r)^N - 1]
     */
    public BigDecimal calculateMonthlyPayment(BigDecimal principal, BigDecimal annualInterestRate, int durationMonths) {
        if (principal == null || principal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("INVALID_PRINCIPAL", "Principal must be greater than zero.");
        }
        if (durationMonths <= 0) {
            throw new BusinessValidationException("INVALID_DURATION", "Duration must be at least 1 month.");
        }
        if (annualInterestRate == null || annualInterestRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(durationMonths), 2, RoundingMode.HALF_UP);
        }

        // Monthly rate r = annualInterestRate / 100 / 12
        BigDecimal monthlyRate = annualInterestRate.divide(TWELVE_HUNDRED, MC);

        // (1 + r)^N
        BigDecimal onePlusRPowN = BigDecimal.ONE.add(monthlyRate).pow(durationMonths, MC);

        // numerator = r * (1 + r)^N
        BigDecimal numerator = monthlyRate.multiply(onePlusRPowN, MC);

        // denominator = (1 + r)^N - 1
        BigDecimal denominator = onePlusRPowN.subtract(BigDecimal.ONE, MC);

        // payment = P * (numerator / denominator)
        BigDecimal monthlyPayment = principal.multiply(numerator.divide(denominator, MC), MC);

        return monthlyPayment.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Generates an amortization schedule with principal, interest, and remaining balance for each month.
     */
    public List<AmortizationScheduleItem> generateSchedule(BigDecimal principal, BigDecimal annualInterestRate,
                                                          int durationMonths, LocalDate startDate) {
        if (startDate == null) {
            startDate = LocalDate.now();
        }

        BigDecimal monthlyPayment = calculateMonthlyPayment(principal, annualInterestRate, durationMonths);
        BigDecimal monthlyRate = (annualInterestRate != null && annualInterestRate.compareTo(BigDecimal.ZERO) > 0)
                ? annualInterestRate.divide(TWELVE_HUNDRED, MC)
                : BigDecimal.ZERO;

        List<AmortizationScheduleItem> items = new ArrayList<>(durationMonths);
        BigDecimal remainingBalance = principal.setScale(2, RoundingMode.HALF_UP);

        for (int month = 1; month <= durationMonths; month++) {
            LocalDate dueDate = startDate.plusMonths(month);
            BigDecimal interestPart = remainingBalance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principalPart;
            BigDecimal paymentAmount;

            if (month == durationMonths) {
                // Final month adjustment to eliminate rounding residues
                principalPart = remainingBalance;
                paymentAmount = principalPart.add(interestPart).setScale(2, RoundingMode.HALF_UP);
                remainingBalance = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                principalPart = monthlyPayment.subtract(interestPart).setScale(2, RoundingMode.HALF_UP);
                paymentAmount = monthlyPayment;
                remainingBalance = remainingBalance.subtract(principalPart).setScale(2, RoundingMode.HALF_UP);
            }

            items.add(new AmortizationScheduleItem(
                    month,
                    dueDate,
                    paymentAmount,
                    principalPart,
                    interestPart,
                    remainingBalance
            ));
        }

        return items;
    }

    public LoanSimulationResponse simulate(LoanProduct product, SimulateLoanRequest request) {
        if (!product.isActive()) {
            throw new BusinessValidationException("PRODUCT_INACTIVE", "Cannot simulate on an inactive loan product.");
        }
        if (request.getAmount().compareTo(product.getMinAmount()) < 0 || request.getAmount().compareTo(product.getMaxAmount()) > 0) {
            throw new BusinessValidationException("AMOUNT_OUT_OF_BOUNDS",
                    String.format("Requested amount %s is out of product bounds [%s, %s]",
                            request.getAmount(), product.getMinAmount(), product.getMaxAmount()));
        }
        if (request.getDurationMonths() < product.getMinDurationMonths() || request.getDurationMonths() > product.getMaxDurationMonths()) {
            throw new BusinessValidationException("DURATION_OUT_OF_BOUNDS",
                    String.format("Requested duration %d months is out of product bounds [%d, %d]",
                            request.getDurationMonths(), product.getMinDurationMonths(), product.getMaxDurationMonths()));
        }

        List<AmortizationScheduleItem> schedule = generateSchedule(
                request.getAmount(),
                product.getInterestRate(),
                request.getDurationMonths(),
                LocalDate.now()
        );

        BigDecimal monthlyPayment = calculateMonthlyPayment(request.getAmount(), product.getInterestRate(), request.getDurationMonths());
        BigDecimal totalPayment = schedule.stream()
                .map(AmortizationScheduleItem::getPaymentAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalInterest = totalPayment.subtract(request.getAmount()).setScale(2, RoundingMode.HALF_UP);

        return new LoanSimulationResponse(
                product.getId(),
                product.getCode(),
                product.getName(),
                request.getAmount(),
                product.getInterestRate(),
                request.getDurationMonths(),
                monthlyPayment,
                totalPayment,
                totalInterest,
                schedule
        );
    }
}
