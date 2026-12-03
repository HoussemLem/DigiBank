package tn.esprit.bankaccount.exception;

import org.springframework.http.HttpStatus;

public class InsufficientFundsException extends BusinessRuleException {
    public InsufficientFundsException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
