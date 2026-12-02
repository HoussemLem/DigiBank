package com.digibank.loancredit.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AmortizationScheduleItem {

    private int number;
    private LocalDate dueDate;
    private BigDecimal paymentAmount;
    private BigDecimal principalPart;
    private BigDecimal interestPart;
    private BigDecimal remainingBalance;

    public AmortizationScheduleItem() {
    }

    public AmortizationScheduleItem(int number, LocalDate dueDate, BigDecimal paymentAmount,
                                  BigDecimal principalPart, BigDecimal interestPart, BigDecimal remainingBalance) {
        this.number = number;
        this.dueDate = dueDate;
        this.paymentAmount = paymentAmount;
        this.principalPart = principalPart;
        this.interestPart = interestPart;
        this.remainingBalance = remainingBalance;
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getPaymentAmount() {
        return paymentAmount;
    }

    public void setPaymentAmount(BigDecimal paymentAmount) {
        this.paymentAmount = paymentAmount;
    }

    public BigDecimal getPrincipalPart() {
        return principalPart;
    }

    public void setPrincipalPart(BigDecimal principalPart) {
        this.principalPart = principalPart;
    }

    public BigDecimal getInterestPart() {
        return interestPart;
    }

    public void setInterestPart(BigDecimal interestPart) {
        this.interestPart = interestPart;
    }

    public BigDecimal getRemainingBalance() {
        return remainingBalance;
    }

    public void setRemainingBalance(BigDecimal remainingBalance) {
        this.remainingBalance = remainingBalance;
    }
}
