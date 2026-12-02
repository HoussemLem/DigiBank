package com.digibank.loancredit.dto;

import com.digibank.loancredit.domain.model.LoanProduct;
import java.math.BigDecimal;

public class LoanProductResponse {

    private Long id;
    private String code;
    private String name;
    private BigDecimal interestRate;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private int minDurationMonths;
    private int maxDurationMonths;
    private boolean active;

    public LoanProductResponse() {
    }

    public LoanProductResponse(LoanProduct product) {
        this.id = product.getId();
        this.code = product.getCode();
        this.name = product.getName();
        this.interestRate = product.getInterestRate();
        this.minAmount = product.getMinAmount();
        this.maxAmount = product.getMaxAmount();
        this.minDurationMonths = product.getMinDurationMonths();
        this.maxDurationMonths = product.getMaxDurationMonths();
        this.active = product.isActive();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(BigDecimal minAmount) {
        this.minAmount = minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(BigDecimal maxAmount) {
        this.maxAmount = maxAmount;
    }

    public int getMinDurationMonths() {
        return minDurationMonths;
    }

    public void setMinDurationMonths(int minDurationMonths) {
        this.minDurationMonths = minDurationMonths;
    }

    public int getMaxDurationMonths() {
        return maxDurationMonths;
    }

    public void setMaxDurationMonths(int maxDurationMonths) {
        this.maxDurationMonths = maxDurationMonths;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
