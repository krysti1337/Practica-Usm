package com.javatest.app.ui;

import com.javatest.app.services.UserService;
import com.javatest.app.ui.component.Notify;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("register")
@PageTitle("Register | Java Trainer")
@AnonymousAllowed
public class RegisterView extends VerticalLayout {

    public RegisterView(UserService userService) {
        addClassName("register-view");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        EmailField email = new EmailField("Email");
        email.setRequiredIndicatorVisible(true);
        email.setWidth("320px");

        TextField displayName = new TextField("Display name");
        displayName.setWidth("320px");

        PasswordField pwd = new PasswordField("Password");
        pwd.setRequiredIndicatorVisible(true);
        pwd.setMinLength(6);
        pwd.setHelperText("Min 6 characters");
        pwd.setWidth("320px");

        PasswordField confirm = new PasswordField("Confirm password");
        confirm.setRequiredIndicatorVisible(true);
        confirm.setWidth("320px");

        Button submit = new Button("Register");
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.addClickShortcut(com.vaadin.flow.component.Key.ENTER);

        submit.addClickListener(e -> {
            if (email.isEmpty() || pwd.isEmpty()) {
                Notify.error("Email and password required");
                return;
            }
            if (!pwd.getValue().equals(confirm.getValue())) {
                Notify.error("Passwords do not match");
                return;
            }
            try {
                userService.register(email.getValue().trim(), pwd.getValue(), displayName.getValue());
                Notify.success("Account created. Please log in.");
                getUI().ifPresent(ui -> ui.navigate("login"));
            } catch (IllegalArgumentException ex) {
                Notify.error(ex.getMessage());
            }
        });

        VerticalLayout form = new VerticalLayout(email, displayName, pwd, confirm, submit);
        form.setPadding(false);

        add(new H1("Create account"),
            form,
            new Anchor("login", "Already have an account? Sign in"));
    }
}
