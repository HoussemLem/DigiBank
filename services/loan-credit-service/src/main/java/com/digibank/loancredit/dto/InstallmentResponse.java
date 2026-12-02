package com.digibank.loancredit.dto;

import com.digibank.loancredit.domain.enums.InstallmentStatus;
import com.digibank.loancredit.domain.model.Installment;
import java.math.BigDecimal;
import java.time.LocalDate;

public class InstallmentResponse {

    private Long id;
    private Long loanItemId;
    private int number;
    private LocalDate dueDate;
    private BigDecimal amount;
    private BigDecimal principalPart;
    private BigDecimal interestPart;
    private InstallmentStatus status;
    private LocalDate paidAt;

    public InstallmentResponse() {
    }

    public InstallmentResponse(Installment inst) {
        this.id = inst.getId();
        if (inst.getLoanItem() != null) {
            this.loanItemId = inst.getLoanItem().getId();
        }
        this.number = inst.getNumber();
        this.dueDate = inst.getDueDate();
        this.amount = inst.getAmount();
        this.principalPart = inst.getPrincipalPart();
        this.interestPart = inst.getInterestPart();
        this.status = inst.getStatus();
        this.paidAt = inst.getPaidAt();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getLoanItemId() {
        return loanItemId;
    }

    public void setLoanItemId(Long loanItemId) {
        this.loanItemId = loanItemId;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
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

    public InstallmentStatus getStatus() {
        return status;
    }

    public void setStatus(InstallmentStatus status) {
        this.status = status;
    }

    public LocalDate getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDate paidAt) {
        this.paidAt = paidAt;
    }
}
