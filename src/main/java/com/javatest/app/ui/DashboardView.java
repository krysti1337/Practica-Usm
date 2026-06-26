package com.javatest.app.ui;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.TestResult;
import com.javatest.app.security.SecurityUtils;
import com.javatest.app.services.StatisticsService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.security.PermitAll;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | Java Trainer")
@PermitAll
public class DashboardView extends VerticalLayout {

    public DashboardView(StatisticsService stats) {
        addClassName("dashboard-view");
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        String email = SecurityUtils.currentUserEmail().orElseThrow();

        add(new H2("Your statistics"));

        // ── Overall card ───────────────────────────────────────────────
        StatisticsService.OverallStats overall = stats.overall(email);
        add(buildOverallCard(overall));

        // ── Per-category cards ─────────────────────────────────────────
        add(new H3("By category"));
        Map<Category, StatisticsService.CategoryStats> byCat = stats.byCategory(email);
        FlexLayout categories = new FlexLayout();
        categories.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        categories.addClassName(LumoUtility.Gap.MEDIUM);
        byCat.values().forEach(cs -> categories.add(buildCategoryCard(cs)));
        add(categories);

        // ── Test history ───────────────────────────────────────────────
        add(new H3("Test history"));
        Grid<TestResult> grid = new Grid<>(TestResult.class, false);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
        grid.addColumn(tr -> fmt.format(tr.getStartedAt())).setHeader("Date").setAutoWidth(true);
        grid.addColumn(tr -> tr.getCorrectCount() + " / " + tr.getTotalQuestions()).setHeader("Score").setAutoWidth(true);
        grid.addColumn(tr -> String.format("%.1f%%", tr.getScorePercent())).setHeader("Percent").setAutoWidth(true);
        grid.setItems(stats.history(email));
        grid.setHeight("400px");
        add(grid);

        Button startNew = new Button("Start a new test", e -> getUI().ifPresent(ui -> ui.navigate(TestSetupView.class)));
        startNew.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(startNew);
    }

    private VerticalLayout buildOverallCard(StatisticsService.OverallStats s) {
        VerticalLayout card = card();
        card.add(new H3("Overall"));
        card.add(new Span(s.correct() + " correct · " + s.incorrect() + " incorrect · " + s.total() + " answers"));
        ProgressBar bar = new ProgressBar(0, 100, s.percent());
        bar.setWidthFull();
        card.add(bar);
        card.add(new Span(String.format("%.1f%% correct", s.percent())));
        return card;
    }

    private VerticalLayout buildCategoryCard(StatisticsService.CategoryStats cs) {
        VerticalLayout card = card();
        card.setWidth("280px");
        card.add(new H3(cs.category().getDisplayName()));
        card.add(new Span(cs.correct() + " / " + cs.total() + " correct"));
        ProgressBar bar = new ProgressBar(0, 100, cs.percent());
        bar.setWidthFull();
        card.add(bar);
        card.add(new Span(String.format("%.1f%%", cs.percent())));
        return card;
    }

    private VerticalLayout card() {
        VerticalLayout v = new VerticalLayout();
        // `stat-card` is themed in styles.css — keeps the visual decision in CSS,
        // not scattered across Java component code.
        v.addClassName("stat-card");
        v.setSpacing(false);
        v.setPadding(true);
        v.setWidth("auto");
        return v;
    }
}
