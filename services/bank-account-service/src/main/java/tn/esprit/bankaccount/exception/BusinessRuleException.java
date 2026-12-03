package tn.esprit.bankaccount.exception;

import org.springframework.http.HttpStatus;

/** A violated business rule. Carries the HTTP status the API should answer with. */
public class BusinessRuleException extends RuntimeException {

    private final HttpStatus status;

    public BusinessRuleException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static BusinessRuleException badRequest(String message) {
        return new BusinessRuleException(HttpStatus.BAD_REQUEST, message);
    }

    public static BusinessRuleException conflict(String message) {
        return new BusinessRuleException(HttpStatus.CONFLICT, message);
    }
}
