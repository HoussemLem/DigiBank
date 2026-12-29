package com.digibank.notification.util;

import com.digibank.notification.exception.UnauthorizedOperationException;
import com.digibank.notification.kafka.UserIdMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.UUID;
import java.util.Set;
import java.util.LinkedHashSet;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public static String getCurrentUsername() {
        Authentication auth = getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return "ANONYMOUS";
        }
        if (auth.getPrincipal() instanceof Jwt jwt) {
            String preferredUsername = jwt.getClaimAsString("preferred_username");
            if (preferredUsername != null && !preferredUsername.isBlank()) {
                return preferredUsername;
            }
            return jwt.getSubject();
        }
        return auth.getName();
    }

    /**
     * The current user's id: the Keycloak "sub" claim, which is a UUID.
     * A "userId" claim, when present, takes precedence.
     */
    public static UUID getCurrentUserId() {
        Authentication auth = getAuthentication();
        if (auth == null) {
            throw new UnauthorizedOperationException("No authenticated user.");
        }
        if (auth.getPrincipal() instanceof Jwt jwt) {
            UUID fromClaim = parseUuid(jwt.getClaimAsString("userId"));
            if (fromClaim != null) {
                return fromClaim;
            }
            UUID fromSubject = parseUuid(jwt.getSubject());
            if (fromSubject != null) {
                return fromSubject;
            }
        }
        UUID fromName = parseUuid(auth.getName());
        if (fromName != null) {
            return fromName;
        }
        throw new UnauthorizedOperationException("The token does not carry a UUID user id (sub).");
    }

    /** Includes the UUID identity and stable legacy bank-account owner-id alias. */
    public static Set<UUID> getCurrentUserIds() {
        UUID subjectId = getCurrentUserId();
        LinkedHashSet<UUID> ids = new LinkedHashSet<>();
        ids.add(subjectId);
        Authentication auth = getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            String bankUserId = bankUserId(jwt);
            if (bankUserId != null) ids.add(UserIdMapper.toUuid(bankUserId));
        }
        return ids;
    }

    private static String bankUserId(Jwt jwt) {
        Object claim = jwt.getClaim("userId");
        if (claim instanceof Number number) return String.valueOf(number.longValue());
        if (claim instanceof String value && !value.isBlank()) {
            try { return String.valueOf(Long.parseLong(value)); } catch (NumberFormatException ignored) { }
        }
        String username = jwt.getClaimAsString("preferred_username");
        if (username != null && username.matches(".*\\d+$")) {
            String digits = username.replaceAll("\\D+", "");
            if (!digits.isBlank()) return digits;
        }
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) return null;
        long hash = subject.hashCode();
        return String.valueOf(hash == Long.MIN_VALUE ? 1L : Math.abs(hash));
    }

    public static boolean hasRole(String role) {
        Authentication auth = getAuthentication();
        if (auth == null) {
            return false;
        }
        String expectedRole = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();
        return authorities.stream().anyMatch(a -> expectedRole.equals(a.getAuthority()));
    }

    public static boolean isClient() {
        return hasRole("CLIENT");
    }

    public static boolean isBankAgent() {
        return hasRole("BANK_AGENT") || hasRole("ADMINISTRATOR");
    }

    public static boolean isAdministrator() {
        return hasRole("ADMINISTRATOR");
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
