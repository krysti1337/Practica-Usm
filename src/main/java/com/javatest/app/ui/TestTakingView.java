package com.javatest.app.ui;

import com.javatest.app.entities.AnswerOption;
import com.javatest.app.entities.Question;
import com.javatest.app.entities.TestResult;
import com.javatest.app.security.SecurityUtils;
import com.javatest.app.services.TestService;
import com.javatest.app.services.TestSession;
import com.javatest.app.ui.component.MarkdownArea;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Sequential question screen (auto-test.online style):
 *  • progress bar + "Question N of M"
 *  • a mode chip — "Select one" vs "Select all that apply" — set BEFORE answering
 *  • question rendered as Markdown (prose + syntax-highlighted code)
 *  • large option buttons; single-answer locks on click, multi-answer toggles then Confirm
 *  • feedback after answering: green = correct & chosen, green outline = correct & missed,
 *    red = wrong & chosen
 */
@Route(value = "test", layout = MainLayout.class)
@PageTitle("Test | Java Trainer")
@PermitAll
public class TestTakingView extends VerticalLayout implements BeforeEnterObserver {

    private final TestSession session;
    private final TestService testService;

    private final ProgressBar progress = new ProgressBar();
    private final Span progressLabel = new Span();
    private final Span modeChip = new Span();
    private final MarkdownArea questionMd = new MarkdownArea();
    private final VerticalLayout optionsBox = new VerticalLayout();
    private final Button confirmBtn = new Button("Confirm answer");
    private final Button nextBtn = new Button("Next question");

    // Per-question transient state (navigation is forward-only, so no need to persist).
    private final List<Button> optionButtons = new ArrayList<>();
    private List<AnswerOption> currentOptions = new ArrayList<>(); // shuffled display order
    private final Set<AnswerOption> working = new LinkedHashSet<>();
    private boolean answered;

    public TestTakingView(TestSession session, TestService testService) {
        this.session = session;
        this.testService = testService;

        addClassName("test-taking-view");
        setSizeFull();
        setPadding(true);
        setSpacing(false);
        setMaxWidth("760px");
        getStyle().set("margin", "0 auto");

        progressLabel.addClassName("progress-label");
        modeChip.addClassName("mode-chip");
        questionMd.addClassName("question-text");

        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        confirmBtn.setVisible(false);
        confirmBtn.setEnabled(false);
        confirmBtn.addClickListener(e -> onConfirmMulti());

        nextBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        nextBtn.setVisible(false);
        nextBtn.addClickListener(e -> onNext());

        optionsBox.setPadding(false);
        optionsBox.setSpacing(true);
        optionsBox.setWidthFull();
        optionsBox.addClassName("options-box");

        HorizontalLayout actions = new HorizontalLayout(confirmBtn, nextBtn);
        actions.addClassName("test-actions");
        actions.setWidthFull();

        add(progress, progressLabel, modeChip, questionMd, optionsBox, actions);
    }

    /** Guard: if the user navigates here without an active test, bounce to setup. */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!session.isActive()) {
            event.forwardTo(TestSetupView.class);
            return;
        }
        renderCurrent();
    }

    private void renderCurrent() {
        Question q = session.currentQuestion();
        boolean multi = q.isMultiSelect();

        working.clear();
        answered = false;
        optionButtons.clear();

        int idx = session.getCurrentIndex();
        int total = session.total();
        progress.setMin(0);
        progress.setMax(total);
        progress.setValue(idx + 1);
        progressLabel.setText("Question " + (idx + 1) + " of " + total);

        modeChip.removeClassName("mode-chip-multi");
        if (multi) {
            modeChip.addClassName("mode-chip-multi");
            modeChip.setText("Select all that apply");
        } else {
            modeChip.setText("Select one answer");
        }

        questionMd.setMarkdown(MarkdownArea.questionWithCode(q.getText(), q.getCodeSnippet()));

        // Shuffle the displayed order so the correct answer isn't always in the same slot.
        currentOptions = new ArrayList<>(q.getOptions());
        Collections.shuffle(currentOptions);

        optionsBox.removeAll();
        for (AnswerOption opt : currentOptions) {
            Button b = new Button();
            b.getElement().appendChild(
                    new Html("<span>" + MarkdownArea.renderInline(opt.getText()) + "</span>").getElement());
            b.addClassName("option-button");
            b.setWidthFull();
            if (multi) {
                b.addClickListener(e -> onToggleMulti(opt, b));
            } else {
                b.addClickListener(e -> onPickSingle(opt));
            }
            optionButtons.add(b);
            optionsBox.add(b);
        }

        confirmBtn.setVisible(multi);
        confirmBtn.setEnabled(false);
        nextBtn.setText(session.isLast() ? "Finish test" : "Next question");
        nextBtn.setVisible(false);
    }

    // ── Single-answer: click locks immediately ────────────────────────
    private void onPickSingle(AnswerOption picked) {
        if (answered) return;
        session.setSingleAnswer(picked);
        answered = true;
        revealFeedback();
    }

    // ── Multi-answer: toggle, then Confirm ─────────────────────────────
    private void onToggleMulti(AnswerOption opt, Button btn) {
        if (answered) return;
        if (working.contains(opt)) {
            working.remove(opt);
            btn.removeClassName("option-selected");
        } else {
            working.add(opt);
            btn.addClassName("option-selected");
        }
        confirmBtn.setEnabled(!working.isEmpty());
    }

    private void onConfirmMulti() {
        if (answered || working.isEmpty()) return;
        session.setMultiAnswer(working);
        answered = true;
        confirmBtn.setVisible(false);
        revealFeedback();
    }

    /** Lock the row and colour each option by correct/selected status. */
    private void revealFeedback() {
        Question q = session.currentQuestion();
        Set<AnswerOption> selected = session.selectedFor(q);
        // Iterate the same shuffled order the buttons were built from.
        for (int i = 0; i < currentOptions.size(); i++) {
            AnswerOption opt = currentOptions.get(i);
            Button btn = optionButtons.get(i);
            btn.setEnabled(false);
            btn.removeClassName("option-selected");
            boolean chosen = selected.contains(opt);
            if (opt.isCorrect() && chosen)       btn.addClassName("option-correct");
            else if (opt.isCorrect())            btn.addClassName("option-missed");
            else if (chosen)                     btn.addClassName("option-wrong");
        }
        nextBtn.setVisible(true);
    }

    private void onNext() {
        if (session.isLast()) {
            TestResult saved = testService.finishAndSave(
                    SecurityUtils.currentUserEmail().orElseThrow(),
                    session.getQuestions(),
                    session.getSelections());
            getUI().ifPresent(ui -> ui.navigate(TestResultView.class, saved.getId()));
        } else {
            session.next();
            renderCurrent();
        }
    }
}
