package com.javatest.app.services;

import com.javatest.app.entities.Role;
import com.javatest.app.entities.User;
import com.javatest.app.repositories.RoleRepository;
import com.javatest.app.repositories.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
    }

    @Transactional
    public User register(String email, String rawPassword, String displayName) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        // Server-side password policy — the client min-length is only a hint.
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already registered");
        }
        User u = new User(email.toLowerCase(), encoder.encode(rawPassword), displayName);
        Role userRole = roles.findByName(Role.USER)
                .orElseThrow(() -> new IllegalStateException("ROLE_USER missing — DataInitializer not run?"));
        u.addRole(userRole);
        return users.save(u);
    }

    @Transactional
    public User loginOrRegisterWithOAuth2(String email, String displayName) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Google account did not provide an email");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Optional<User> existing = users.findByEmailIgnoreCase(normalizedEmail);
        if (existing.isPresent()) {
            return existing.get();
        }

        User user = new User(normalizedEmail, encoder.encode(UUID.randomUUID().toString()), displayName);
        Role userRole = roles.findByName(Role.USER)
                .orElseThrow(() -> new IllegalStateException("ROLE_USER missing — DataInitializer not run?"));
        user.addRole(userRole);
        return users.save(user);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return users.findByEmailIgnoreCase(email);
    }
}
