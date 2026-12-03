package tn.esprit.bankaccount.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class AccountNumberGenerator {

    private final SecureRandom random = new SecureRandom();

    /** "TN" + 18 digits. Uniqueness is checked by the caller. */
    public String next() {
        StringBuilder sb = new StringBuilder("TN");
        for (int i = 0; i < 18; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
