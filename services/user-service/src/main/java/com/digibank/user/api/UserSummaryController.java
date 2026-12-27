package com.digibank.user.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserSummaryController {

    /** Returns the authenticated user's identity claims for service-to-service KYC checks. */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('CLIENT') or hasRole('BANK_AGENT') or hasRole('ADMINISTRATOR')")
    public UserSummaryResponse getOwnSummary(@PathVariable String id, Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof Jwt jwt) || !id.equals(jwt.getSubject())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only read your own profile summary.");
        }
        String username = jwt.getClaimAsString("preferred_username");
        return new UserSummaryResponse(jwt.getSubject(), username, jwt.getClaimAsString("email"));
    }
}
