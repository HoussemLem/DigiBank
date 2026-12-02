package com.digibank.loancredit.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;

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

    public static Long getCurrentUserId() {
        Authentication auth = getAuthentication();
        if (auth == null) {
            return 1L;
        }
        if (auth.getPrincipal() instanceof Jwt jwt) {
            Object userIdClaim = jwt.getClaim("userId");
            if (userIdClaim instanceof Number num) {
                return num.longValue();
            } else if (userIdClaim instanceof String str) {
                try {
                    return Long.parseLong(str);
                } catch (NumberFormatException ignored) {
                }
            }
            // If username ends with digits (e.g. client1, agent1, user2)
            String username = jwt.getClaimAsString("preferred_username");
            if (username != null && username.matches(".*\\d+$")) {
                String digits = username.replaceAll("\\D+", "");
                if (!digits.isBlank()) {
                    try {
                        return Long.parseLong(digits);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        // Fallback to username matching digits if standard Principal
        String name = auth.getName();
        if (name != null && name.matches(".*\\d+$")) {
            String digits = name.replaceAll("\\D+", "");
            if (!digits.isBlank()) {
                try {
                    return Long.parseLong(digits);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 1L;
    }

    public static boolean hasRole(String role) {
        Authentication auth = getAuthentication();
        if (auth == null) {
            return false;
        }
        String expectedRole = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();
        return authorities.stream().anyMatch(a -> a.getAuthority().equals(expectedRole));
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
}
