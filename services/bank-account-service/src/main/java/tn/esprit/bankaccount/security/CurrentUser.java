package tn.esprit.bankaccount.security;

import java.util.Optional;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import tn.esprit.bankaccount.entity.BankAccount;

/** Reads the caller's identity from the JWT (userId claim) – no call to the User Service. */
@Component
public class CurrentUser {

    /** changed_by value used for automatic actions (Kafka listeners, scheduled jobs). */
    public static final long SYSTEM_ID = 0L;

    private static final Set<String> STAFF_ROLES = Set.of(
            "ROLE_ADMIN", "ROLE_ADMINISTRATOR", "ROLE_BANK_AGENT", "ROLE_SERVICE");

    private Optional<Jwt> jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return Optional.of(jwt);
        }
        return Optional.empty();
    }

    /** ADMIN, ADMINISTRATOR, BANK_AGENT or an internal service account. */
    public boolean isStaff() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return true; // allow in local dev without JWT
        }
        return auth.getAuthorities().stream().anyMatch(a -> STAFF_ROLES.contains(a.getAuthority()));
    }

    public Long userId() {
        Optional<Jwt> maybeJwt = jwt();
        if (maybeJwt.isEmpty()) {
            return 1L; // Fallback for local testing without JWT
        }
        Jwt jwt = maybeJwt.get();
        Object claim = jwt.getClaim("userId");
        if (claim instanceof Number n) {
            return n.longValue();
        }
        if (claim instanceof String s) {
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException ignored) {
                // falls through
            }
        }
        String username = jwt.getClaimAsString("preferred_username");
        if (username != null && username.matches(".*\\d+$")) {
            String digits = username.replaceAll("\\D+", "");
            if (!digits.isBlank()) {
                try {
                    return Long.parseLong(digits);
                } catch (NumberFormatException ignored) {
                    // falls through
                }
            }
        }
        if (jwt.getSubject() != null && !jwt.getSubject().isBlank()) {
            long hash = jwt.getSubject().hashCode();
            return hash == Long.MIN_VALUE ? 1L : Math.abs(hash);
        }
        throw new AccessDeniedException("Missing or invalid 'userId' claim in the token");
    }

    /** Who to record in the audit trail: the userId claim, or SYSTEM_ID for service accounts. */
    public Long actorId() {
        try {
            return userId();
        } catch (AccessDeniedException e) {
            return SYSTEM_ID;
        }
    }

    public void assertCanAccess(BankAccount account) {
        if (isStaff()) {
            return;
        }
        if (!account.getOwnerId().equals(userId())) {
            throw new AccessDeniedException("You are not allowed to access this account");
        }
    }
}
