package com.javatest.app.security;

import com.javatest.app.ui.LoginView;
import com.vaadin.flow.spring.security.VaadinWebSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Integrates Spring Security with Vaadin's request pipeline.
 * <p>
 * {@link VaadinWebSecurity} wires the Vaadin filter chain and applies view-level annotations
 * ({@code @AnonymousAllowed}, {@code @PermitAll}, {@code @RolesAllowed}) for authorization.
 * <p>
 * Hardening: X-Frame-Options is {@code SAMEORIGIN} (not disabled) to block clickjacking, a
 * Content-Security-Policy is set, and the H2-console relaxations are applied only when the
 * {@code dev} profile is active (the console isn't even enabled in prod).
 */
@Configuration
public class SecurityConfig extends VaadinWebSecurity {

    private final Environment environment;
    private final GoogleOAuth2UserService googleOAuth2UserService;

    public SecurityConfig(Environment environment, GoogleOAuth2UserService googleOAuth2UserService) {
        this.environment = environment;
        this.googleOAuth2UserService = googleOAuth2UserService;
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        boolean dev = environment.matchesProfiles("dev");

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(AntPathRequestMatcher.antMatcher("/register")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/images/**")).permitAll());

        if (dev) {
            // H2 console only exists in dev — relax just for it, only here.
            http.authorizeHttpRequests(auth -> auth
                    .requestMatchers(AntPathRequestMatcher.antMatcher("/h2/**")).permitAll());
            http.csrf(csrf -> csrf.ignoringRequestMatchers(AntPathRequestMatcher.antMatcher("/h2/**")));
        }

        // SAMEORIGIN keeps the H2 console iframe working while blocking cross-origin framing.
        http.headers(h -> h
                .frameOptions(frame -> frame.sameOrigin())
                .contentSecurityPolicy(csp -> csp.policyDirectives(CSP)));

        super.configure(http);
        setLoginView(http, LoginView.class);
        if (googleOAuthConfigured()) {
            http.oauth2Login(oauth -> oauth
                    .loginPage("/login")
                    .defaultSuccessUrl("/", true)
                    .userInfoEndpoint(userInfo -> userInfo
                            .userService(googleOAuth2UserService)
                            .oidcUserService(googleOAuth2UserService::loadOidcUser)));
        }
    }

    private boolean googleOAuthConfigured() {
        return hasText(environment.getProperty("spring.security.oauth2.client.registration.google.client-id"))
                && hasText(environment.getProperty("spring.security.oauth2.client.registration.google.client-secret"));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * Vaadin Flow needs 'unsafe-inline'/'unsafe-eval' in script-src (bootstrap + Element.executeJs),
     * so script CSP can't be locked all the way down — but object/base/frame-ancestors and the
     * default/img/font/connect sources are restricted, which still blocks external script/object
     * injection and cross-origin framing. highlight.js is served locally ('self').
     */
    private static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self' 'unsafe-inline' 'unsafe-eval'",
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
            "font-src 'self' https://fonts.gstatic.com data:",   // Vaadin icon fonts are data: URIs
            "img-src 'self' data:",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "frame-ancestors 'self'");

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
