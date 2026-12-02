package com.digibank.loancredit.domain.model;

import com.digibank.loancredit.domain.enums.LoanStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "loan_items")
public class LoanItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "application_id", nullable = false, unique = true)
    private Long applicationId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "contract_number", nullable = false, unique = true, length = 100)
    private String contractNumber;

    @Column(name = "principal", nullable = false, precision = 15, scale = 2)
    private BigDecimal principal;

    @Column(name = "interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate;

    @Column(name = "remaining_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal remainingBalance;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private LoanStatus status = LoanStatus.PENDING_DISBURSEMENT;

    @OneToMany(mappedBy = "loanItem", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Installment> installments = new ArrayList<>();

    public LoanItem() {
    }

    public LoanItem(Long productId, Long applicationId, Long accountId, String contractNumber,
                    BigDecimal principal, BigDecimal interestRate, LocalDate startDate, LocalDate endDate) {
        this.productId = productId;
        this.applicationId = applicationId;
        this.accountId = accountId;
        this.contractNumber = contractNumber;
        this.principal = principal;
        this.interestRate = interestRate;
        this.remainingBalance = principal;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = LoanStatus.PENDING_DISBURSEMENT;
    }

    public void disburse() {
        if (this.status != LoanStatus.PENDING_DISBURSEMENT) {
            throw new IllegalStateException("Loan item can only be disbursed from PENDING_DISBURSEMENT. Current status: " + this.status);
        }
        this.status = LoanStatus.ACTIVE;
    }

    public void activate() {
        this.status = LoanStatus.ACTIVE;
    }

    public void cancelDisbursement() {
        if (this.status != LoanStatus.PENDING_DISBURSEMENT) {
            throw new IllegalStateException("Disbursement can only be cancelled from PENDING_DISBURSEMENT. Current status: " + this.status);
        }
        this.status = LoanStatus.DISBURSEMENT_FAILED;
    }

    public void registerPayment(BigDecimal amount) {
        if (this.status != LoanStatus.ACTIVE) {
            throw new IllegalStateException("Payments can only be registered on ACTIVE loans. Current status: " + this.status);
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        BigDecimal newBalance = this.remainingBalance.subtract(amount);
        if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
            this.remainingBalance = BigDecimal.ZERO.setScale(2, java.math.RoundingMode.HALF_UP);
            close();
        } else {
            this.remainingBalance = newBalance.setScale(2, java.math.RoundingMode.HALF_UP);
        }
    }

    public void close() {
        this.status = LoanStatus.CLOSED;
    }

    public void addInstallment(Installment installment) {
        installments.add(installment);
        installment.setLoanItem(this);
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

    public List<Installment> getInstallments() {
        return installments;
    }

    public void setInstallments(List<Installment> installments) {
        this.installments = installments;
    }
}
