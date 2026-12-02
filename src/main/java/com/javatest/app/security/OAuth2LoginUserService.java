package com.javatest.app.security;

import com.javatest.app.entities.Role;
import com.javatest.app.entities.User;
import com.javatest.app.services.UserService;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OAuth2LoginUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private static final String GITHUB_EMAILS_URL = "https://api.github.com/user/emails";

    private final DefaultOAuth2UserService oauth2Delegate = new DefaultOAuth2UserService();
    private final OidcUserService oidcDelegate = new OidcUserService();
    private final RestClient restClient = RestClient.create();
    private final UserService users;

    public OAuth2LoginUserService(UserService users) {
        this.users = users;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User providerUser = oauth2Delegate.loadUser(request);
        String provider = request.getClientRegistration().getRegistrationId();

        User user;
        if ("google".equals(provider)) {
            user = findOrCreateVerifiedUser(provider,
                    (String) providerUser.getAttribute("email"),
                    (String) providerUser.getAttribute("name"),
                    Boolean.TRUE.equals(providerUser.getAttribute("email_verified")));
        } else if ("github".equals(provider)) {
            String email = findVerifiedGitHubEmail(request);
            String name = providerUser.getAttribute("name");
            if (name == null || name.isBlank()) {
                name = providerUser.getAttribute("login");
            }
            user = findOrCreateVerifiedUser(provider, email, name, true);
        } else {
            throw oauthError("unsupported_provider");
        }

        Map<String, Object> attributes = new HashMap<>(providerUser.getAttributes());
        attributes.put("email", user.getEmail());
        return new DefaultOAuth2User(authorities(user), attributes, "email");
    }

    public OidcUser loadOidcUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        if (!"google".equals(request.getClientRegistration().getRegistrationId())) {
            throw oauthError("unsupported_provider");
        }

        OidcUser providerUser = oidcDelegate.loadUser(request);
        User user = findOrCreateVerifiedUser(
                "google",
                providerUser.getEmail(),
                providerUser.getFullName(),
                Boolean.TRUE.equals(providerUser.getEmailVerified()));

        return new DefaultOidcUser(authorities(user), providerUser.getIdToken(), "email");
    }

    private String findVerifiedGitHubEmail(OAuth2UserRequest request) {
        List<Map<String, Object>> emails = restClient.get()
                .uri(GITHUB_EMAILS_URL)
                .headers(headers -> {
                    headers.setBearerAuth(request.getAccessToken().getTokenValue());
                    headers.set(HttpHeaders.ACCEPT, "application/vnd.github+json");
                    headers.set("X-GitHub-Api-Version", "2022-11-28");
                    headers.set(HttpHeaders.USER_AGENT, "Java-Interview-Trainer");
                })
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        if (emails == null) {
            throw oauthError("github_email_unavailable");
        }

        return emails.stream()
                .filter(email -> Boolean.TRUE.equals(email.get("verified")))
                .sorted((first, second) ->
                        Boolean.compare(Boolean.TRUE.equals(second.get("primary")),
                                Boolean.TRUE.equals(first.get("primary"))))
                .map(email -> email.get("email"))
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .findFirst()
                .orElseThrow(() -> oauthError("github_verified_email_required"));
    }

    private User findOrCreateVerifiedUser(String provider, String email, String name, boolean verified) {
        if (!"google".equals(provider) && !"github".equals(provider)) {
            throw oauthError("unsupported_provider");
        }
        if (!verified || email == null || email.isBlank()) {
            throw oauthError("verified_email_required");
        }
        return users.loginOrRegisterWithOAuth2(email, name);
    }

    private static OAuth2AuthenticationException oauthError(String code) {
        return new OAuth2AuthenticationException(new OAuth2Error(code));
    }

    private static Set<SimpleGrantedAuthority> authorities(User user) {
        return user.getRoles().stream()
                .map(Role::getName)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }
}
