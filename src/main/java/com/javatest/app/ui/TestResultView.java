package com.javatest.app.ui;

import com.javatest.app.entities.*;
import com.javatest.app.security.SecurityUtils;
import com.javatest.app.services.TestSession;
import com.javatest.app.services.TestService;
import com.javatest.app.ui.component.MarkdownArea;
import com.javatest.app.ui.component.Notify;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.PermitAll;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Route(value = "test/result", layout = MainLayout.class)
@PageTitle("Result | Java Trainer")
@PermitAll
public class TestResultView extends VerticalLayout implements HasUrlParameter<Long> {

    private final TestService testService;
    private final TestSession session;

    public TestResultView(TestService testService, TestSession session) {
        this.testService = testService;
        this.session = session;
        addClassName("test-result-view");
        setPadding(true);
        setSpacing(false);
        setMaxWidth("860px");
        getStyle().set("margin", "0 auto");
    }

    @Override
    public void setParameter(BeforeEvent event, Long id) {
        removeAll();

        // Owner-scoped load: prevents IDOR (enumerating /test/result/{id} for other users).
        String email = SecurityUtils.currentUserEmail().orElse(null);
        boolean admin = SecurityUtils.hasRole(Role.ADMIN);
        Optional<TestResult> found = (email == null)
                ? Optional.empty()
                : testService.loadForUser(id, email, admin);

        if (found.isEmpty()) {
            Notify.error("That result was not found.");
            event.forwardTo(DashboardView.class);
            return;
        }
        TestResult tr = found.get();

        add(buildSummary(tr));

        Div questions = new Div();
        questions.addClassName("review-list");
        int n = 1;
        for (TestResultDetail d : tr.getDetails()) {
            questions.add(buildQuestionCard(d, n++));
        }
        add(questions);

        add(buildActions());
    }

    // ── Summary header ─────────────────────────────────────────────────
    private Div buildSummary(TestResult tr) {
        Div card = new Div();
        card.addClassName("result-summary");

        Span eyebrow = new Span("Test review");
        eyebrow.addClassName("eyebrow");

        H1 score = new H1(tr.getCorrectCount() + " / " + tr.getTotalQuestions());
        score.addClassName("summary-score");

        Span pct = new Span(String.format("%.0f%% correct", tr.getScorePercent()));
        pct.addClassName("summary-pct");

        ProgressBar bar = new ProgressBar(0, 100, tr.getScorePercent());
        bar.addClassName("summary-bar");
        bar.setWidthFull();

        HorizontalLayout stats = new HorizontalLayout(
                stat(String.valueOf(tr.getCorrectCount()), "Correct", "stat-correct"),
                stat(String.valueOf(tr.getIncorrectCount()), "Incorrect", "stat-wrong"),
                stat(String.format("%.0f%%", tr.getScorePercent()), "Accuracy", null));
        stats.addClassName("summary-stats");

        card.add(eyebrow, score, pct, bar, stats);

        // Per-category breakdown for THIS test
        Map<Category, int[]> byCat = new EnumMap<>(Category.class); // [correct, total]
        for (TestResultDetail d : tr.getDetails()) {
            int[] c = byCat.computeIfAbsent(d.getCategory(), k -> new int[2]);
            if (d.isCorrect()) c[0]++;
            c[1]++;
        }
        if (byCat.size() > 1) {
            Div cats = new Div();
            cats.addClassName("summary-cats");
            byCat.forEach((cat, c) -> {
                Span chip = new Span(cat.getDisplayName() + " · " + c[0] + "/" + c[1]);
                chip.addClassName("cat-chip");
                cats.add(chip);
            });
            card.add(cats);
        }
        return card;
    }

    private Div stat(String value, String label, String valueClass) {
        Div d = new Div();
        d.addClassName("stat");
        Span v = new Span(value);
        v.addClassName("stat-value");
        if (valueClass != null) v.addClassName(valueClass);
        Span l = new Span(label);
        l.addClassName("stat-label");
        d.add(v, l);
        return d;
    }

    // ── One question review card ───────────────────────────────────────
    private Div buildQuestionCard(TestResultDetail d, int n) {
        Question q = d.getQuestion();
        Div card = new Div();
        card.addClassNames("review-card", d.isCorrect() ? "is-correct" : "is-wrong");

        // header: index + status pill + (multi tag)
        Span index = new Span("Q" + n);
        index.addClassName("review-index");
        Span pill = new Span(d.isCorrect() ? "Correct" : "Incorrect");
        pill.addClassNames("result-pill", d.isCorrect() ? "pill-correct" : "pill-wrong");
        HorizontalLayout head = new HorizontalLayout(index, pill);
        head.addClassName("review-head");
        head.setAlignItems(HorizontalLayout.Alignment.CENTER);
        if (q.isMultiSelect()) {
            Span tag = new Span("Multiple answers");
            tag.addClassName("multi-tag");
            head.add(tag);
        }
        card.add(head);

        card.add(new MarkdownArea(MarkdownArea.questionWithCode(q.getText(), q.getCodeSnippet())));

        // options with status markers
        Div opts = new Div();
        opts.addClassName("review-options");
        for (AnswerOption opt : q.getOptions()) {
            boolean chosen = d.wasSelected(opt);
            Div line = new Div();
            line.addClassName("review-opt");
            String marker;
            if (opt.isCorrect() && chosen)      { line.addClassName("opt-correct"); marker = "✓"; }
            else if (opt.isCorrect())           { line.addClassName("opt-missed");  marker = "○"; }
            else if (chosen)                    { line.addClassName("opt-wrong");   marker = "✗"; }
            else                                { line.addClassName("opt-neutral"); marker = "·"; }

            Span mk = new Span(marker);
            mk.addClassName("opt-marker");
            Span body = new Span();
            body.getElement().appendChild(
                    new Html("<span>" + MarkdownArea.renderInline(opt.getText()) + "</span>").getElement());
            line.add(mk, body);
            if (opt.isCorrect() && !chosen) {
                Span note = new Span("missed");
                note.addClassName("opt-note");
                line.add(note);
            }
            opts.add(line);
        }
        card.add(opts);

        String explanation = q.getExplanation();
        if (explanation != null && !explanation.isBlank()) {
            Div callout = new Div();
            callout.addClassName("explanation-callout");
            Span lab = new Span("Why");
            lab.addClassName("callout-label");
            callout.add(lab, new MarkdownArea(explanation));
            card.add(callout);
        }
        return card;
    }

    private Div buildActions() {
        Button backDash = new Button("Back to dashboard",
                e -> getUI().ifPresent(ui -> ui.navigate(DashboardView.class)));
        Button newTest = new Button("Start a new test", e -> {
            session.clear();
            getUI().ifPresent(ui -> ui.navigate(TestSetupView.class));
        });
        newTest.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout bar = new HorizontalLayout(backDash, newTest);
        bar.addClassName("result-actions");
        Div wrap = new Div(bar);
        wrap.addClassName("result-actions-wrap");
        return wrap;
    }

}
