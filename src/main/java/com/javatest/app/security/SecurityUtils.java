package com.javatest.app.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Static helpers for reading the current user from anywhere in the Vaadin UI thread. */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static Optional<String> currentUserEmail() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || "anonymousUser".equals(a.getPrincipal())) {
            return Optional.empty();
        }
        return Optional.ofNullable(a.getName());
    }

    public static boolean hasRole(String role) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null) return false;
        return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals(role));
    }
}
