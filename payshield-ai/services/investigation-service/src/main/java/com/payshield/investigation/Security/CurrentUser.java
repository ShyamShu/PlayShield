
package com.payshield.investigation.Security;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

public final class CurrentUser {

    private final UUID id;
    private final Set<String> roles;

    private CurrentUser(UUID id, Set<String> roles) {
        this.id = id;
        this.roles = Set.copyOf(roles);
    }

    public static CurrentUser from(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Authenticated user is required");
        }

        UUID userId;

        try {
            // JWT subject contains the user's UUID.
            userId = UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid authenticated user ID");
        }

        Set<String> roles = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return new CurrentUser(userId, roles);
    }

    public UUID id() {
        return id;
    }

    public boolean hasRole(String role) {
        String authority = role.startsWith("ROLE_")
                ? role
                : "ROLE_" + role;

        return roles.contains(authority);
    }
}
