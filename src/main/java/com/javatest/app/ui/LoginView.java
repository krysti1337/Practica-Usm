package com.javatest.app.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.springframework.core.env.Environment;

/**
 * Vaadin's {@code LoginForm} component renders an accessible email+password form and
 * POSTs to "/login" automatically — Spring Security handles the POST.
 * If "?error" is present in the URL we surface the built-in error message.
 */
@Route("login")
@PageTitle("Login | Java Trainer")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm login = new LoginForm();

    public LoginView(Environment environment) {
        addClassName("login-view");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        login.setAction("login");
        login.setForgotPasswordButtonVisible(false);

        // The form field is still submitted as "username" (Spring Security reads that param),
        // but the visible label should say "Email" since that's what we authenticate with.
        LoginI18n i18n = LoginI18n.createDefault();
        i18n.getForm().setUsername("Email");
        login.setI18n(i18n);

        add(new H1("Java Interview Trainer"), login);
        Span separator = new Span("or");
        separator.addClassName("login-separator");
        add(separator);
        addProviderLogin(environment, "google", "Continue with Google", "Google");
        addProviderLogin(environment, "github", "Continue with GitHub", "GitHub");
        add(new Anchor("register", "Create an account"));
    }

    private void addProviderLogin(Environment environment, String provider, String label, String name) {
        String clientId = environment.getProperty(
                "spring.security.oauth2.client.registration." + provider + ".client-id");
        String clientSecret = environment.getProperty(
                "spring.security.oauth2.client.registration." + provider + ".client-secret");
        if (clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank()) {
            Anchor loginLink = new Anchor("/oauth2/authorization/" + provider, label);
            loginLink.setRouterIgnore(true);
            loginLink.addClassName("google-login-link");
            add(loginLink);
            return;
        }

        Button disabledLogin = new Button(label);
        disabledLogin.addClassName("google-login-link");
        disabledLogin.setEnabled(false);
        Span setupHint = new Span(name + " sign-in is not configured. Set its OAuth client ID and secret.");
        setupHint.addClassName("google-login-hint");
        add(disabledLogin, setupHint);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // Spring Security redirects here with ?error on bad creds.
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            login.setError(true);
        }
    }
}
