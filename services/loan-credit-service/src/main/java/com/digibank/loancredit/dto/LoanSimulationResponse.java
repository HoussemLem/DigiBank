package com.digibank.loancredit.dto;

import java.math.BigDecimal;
import java.util.List;

public class LoanSimulationResponse {

    private Long productId;
    private String productCode;
    private String productName;
    private BigDecimal principal;
    private BigDecimal interestRate;
    private int durationMonths;
    private BigDecimal monthlyPayment;
    private BigDecimal totalPayment;
    private BigDecimal totalInterest;
    private List<AmortizationScheduleItem> schedule;

    public LoanSimulationResponse() {
    }

    public LoanSimulationResponse(Long productId, String productCode, String productName,
                                  BigDecimal principal, BigDecimal interestRate, int durationMonths,
                                  BigDecimal monthlyPayment, BigDecimal totalPayment, BigDecimal totalInterest,
                                  List<AmortizationScheduleItem> schedule) {
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.principal = principal;
        this.interestRate = interestRate;
        this.durationMonths = durationMonths;
        this.monthlyPayment = monthlyPayment;
        this.totalPayment = totalPayment;
        this.totalInterest = totalInterest;
        this.schedule = schedule;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public void setPrincipal(BigDecimal principal) {
        this.principal = principal;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    public int getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(int durationMonths) {
        this.durationMonths = durationMonths;
    }

    public BigDecimal getMonthlyPayment() {
        return monthlyPayment;
    }

    public void setMonthlyPayment(BigDecimal monthlyPayment) {
        this.monthlyPayment = monthlyPayment;
    }

    public BigDecimal getTotalPayment() {
        return totalPayment;
    }

    public void setTotalPayment(BigDecimal totalPayment) {
        this.totalPayment = totalPayment;
    }

    public BigDecimal getTotalInterest() {
        return totalInterest;
    }

    public void setTotalInterest(BigDecimal totalInterest) {
        this.totalInterest = totalInterest;
    }

    public List<AmortizationScheduleItem> getSchedule() {
        return schedule;
    }

    public void setSchedule(List<AmortizationScheduleItem> schedule) {
        this.schedule = schedule;
    }
}
