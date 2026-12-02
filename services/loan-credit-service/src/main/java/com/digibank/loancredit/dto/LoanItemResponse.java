package com.digibank.loancredit.dto;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.enums.LoanStatus;
import com.digibank.loancredit.domain.model.LoanItem;
import java.math.BigDecimal;
import java.time.LocalDate;

public class LoanItemResponse {

    private Long id;
    private Long productId;
    private Long applicationId;
    private Long accountId;
    private String contractNumber;
    private BigDecimal principal;
    private BigDecimal interestRate;
    private BigDecimal remainingBalance;
    private LocalDate startDate;
    private LocalDate endDate;
    private LoanStatus status;
    private int totalInstallments;
    private int paidInstallments;
    private int pendingInstallments;
    private int lateInstallments;

    public LoanItemResponse() {
    }

    public LoanItemResponse(LoanItem item) {
        this.id = item.getId();
        this.productId = item.getProductId();
        this.applicationId = item.getApplicationId();
        this.accountId = item.getAccountId();
        this.contractNumber = item.getContractNumber();
        this.principal = item.getPrincipal();
        this.interestRate = item.getInterestRate();
        this.remainingBalance = item.getRemainingBalance();
        this.startDate = item.getStartDate();
        this.endDate = item.getEndDate();
        this.status = item.getStatus();
        if (item.getInstallments() != null) {
            this.totalInstallments = item.getInstallments().size();
            this.paidInstallments = (int) item.getInstallments().stream()
                    .filter(i -> i.getStatus() == InstallmentStatus.PAID)
                    .count();
            this.pendingInstallments = (int) item.getInstallments().stream()
                    .filter(i -> i.getStatus() == InstallmentStatus.PENDING)
                    .count();
            this.lateInstallments = (int) item.getInstallments().stream()
                    .filter(i -> i.getStatus() == InstallmentStatus.LATE)
                    .count();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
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

    public BigDecimal getRemainingBalance() {
        return remainingBalance;
    }

    public void setRemainingBalance(BigDecimal remainingBalance) {
        this.remainingBalance = remainingBalance;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }

    public int getTotalInstallments() {
        return totalInstallments;
    }

    public void setTotalInstallments(int totalInstallments) {
        this.totalInstallments = totalInstallments;
    }

    public int getPaidInstallments() {
        return paidInstallments;
    }

    public void setPaidInstallments(int paidInstallments) {
        this.paidInstallments = paidInstallments;
    }

    public int getPendingInstallments() {
        return pendingInstallments;
    }

    public void setPendingInstallments(int pendingInstallments) {
        this.pendingInstallments = pendingInstallments;
    }

    public int getLateInstallments() {
        return lateInstallments;
    }

    public void setLateInstallments(int lateInstallments) {
        this.lateInstallments = lateInstallments;
    }
}
