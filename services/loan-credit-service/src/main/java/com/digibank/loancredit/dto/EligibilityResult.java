package com.digibank.loancredit.dto;

import java.math.BigDecimal;
import java.util.List;

public class EligibilityResult {

    private boolean eligible;
    private String failedCriteria;
    private String message;
    private boolean canReapply;
    private BigDecimal calculatedMonthlyPayment;
    private List<String> reasons;

    public EligibilityResult() {
    }

    public static EligibilityResult eligible(BigDecimal monthlyPayment) {
        EligibilityResult res = new EligibilityResult();
        res.setEligible(true);
        res.setCanReapply(true);
        res.setCalculatedMonthlyPayment(monthlyPayment);
        res.setMessage("Loan application criteria satisfied.");
        return res;
    }

    public static EligibilityResult ineligible(String failedCriteria, String message, boolean canReapply) {
        EligibilityResult res = new EligibilityResult();
        res.setEligible(false);
        res.setFailedCriteria(failedCriteria);
        res.setMessage(message);
        res.setCanReapply(canReapply);
        return res;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public String getFailedCriteria() {
        return failedCriteria;
    }

    public void setFailedCriteria(String failedCriteria) {
        this.failedCriteria = failedCriteria;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isCanReapply() {
        return canReapply;
    }

    public void setCanReapply(boolean canReapply) {
        this.canReapply = canReapply;
    }

    public BigDecimal getCalculatedMonthlyPayment() {
        return calculatedMonthlyPayment;
    }

    public void setCalculatedMonthlyPayment(BigDecimal calculatedMonthlyPayment) {
        this.calculatedMonthlyPayment = calculatedMonthlyPayment;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }
}
