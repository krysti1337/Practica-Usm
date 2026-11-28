package com.javatest.app.ui;

import com.javatest.app.entities.Role;
import com.javatest.app.security.SecurityUtils;
import com.javatest.app.ui.admin.AdminQuestionListView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.theme.lumo.LumoUtility;
import com.vaadin.flow.spring.security.AuthenticationContext;

/**
 * Top-level chrome: drawer with navigation + header with logout. All authenticated views
 * use this as their parent layout (declared via @Route(layout = MainLayout.class)).
 *
 * <p>highlight.js is loaded here (not on the AppShell) so the CDN fetch only happens for
 * authenticated, question-bearing views — login/register stay lean. {@link MarkdownArea}
 * calls {@code window.hljs} to colourise fenced code blocks.
 */
public class MainLayout extends AppLayout {

    private final AuthenticationContext authContext;

    public MainLayout(AuthenticationContext authContext) {
        this.authContext = authContext;

        // highlight.js is self-hosted (src/main/resources/META-INF/resources/hljs) — no CDN
        // (works offline, no supply-chain/SRI risk, satisfies CSP 'self'). Loaded via the Page
        // API (not @JavaScript) so it stays an external static resource and isn't pulled into
        // the Vite frontend bundle.
        UI.getCurrent().getPage().addJavaScript("/hljs/highlight.min.js");
        UI.getCurrent().getPage().addStyleSheet("/hljs/github-dark.min.css");

        addToNavbar(buildHeader());
        addToDrawer(buildDrawer());
    }

    private HorizontalLayout buildHeader() {
        H2 title = new H2("Java Interview Trainer");
        title.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);
        title.addClassName("mobile-app-title");

        Span userBadge = new Span(SecurityUtils.currentUserEmail().orElse("guest"));
        userBadge.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.Margin.End.MEDIUM);
        userBadge.addClassName("mobile-user-badge");

        Button logout = new Button("Logout", e -> authContext.logout());
        logout.addClassNames(LumoUtility.Margin.End.MEDIUM);
        logout.addClassName("mobile-logout");

        HorizontalLayout bar = new HorizontalLayout(new DrawerToggle(), title);
        bar.addClassName("mobile-app-header");
        bar.setAlignItems(HorizontalLayout.Alignment.CENTER);
        bar.setWidthFull();
        bar.expand(title);
        bar.add(userBadge, logout);
        bar.addClassNames(LumoUtility.Padding.Horizontal.MEDIUM);
        return bar;
    }

    private VerticalLayout buildDrawer() {
        SideNav nav = new SideNav();
        nav.setWidthFull();
        nav.addItem(new SideNavItem("Dashboard",  DashboardView.class));
        nav.addItem(new SideNavItem("New Test",   TestSetupView.class));
        if (SecurityUtils.hasRole(Role.ADMIN)) {
            nav.addItem(new SideNavItem("Admin: Questions", AdminQuestionListView.class));
        }
        VerticalLayout drawer = new VerticalLayout(nav);
        drawer.setPadding(false);
        drawer.setSpacing(false);
        drawer.setWidthFull();
        return drawer;
    }
}
