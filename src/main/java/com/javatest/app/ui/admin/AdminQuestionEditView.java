package com.javatest.app.ui.admin;

import com.javatest.app.entities.AnswerOption;
import com.javatest.app.entities.Category;
import com.javatest.app.entities.Question;
import com.javatest.app.entities.QuestionType;
import com.javatest.app.services.QuestionService;
import com.javatest.app.ui.MainLayout;
import com.javatest.app.ui.component.MarkdownArea;
import com.javatest.app.ui.component.MarkdownEditor;
import com.javatest.app.ui.component.Notify;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.RolesAllowed;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Route(value = "admin/questions/edit", layout = MainLayout.class)
@PageTitle("Edit question | Java Trainer")
@RolesAllowed("ROLE_ADMIN")
public class AdminQuestionEditView extends VerticalLayout implements HasUrlParameter<Long> {

    private final QuestionService service;

    // Long-form prose uses the toolbar editor; code + options stay plain inputs.
    private final MarkdownEditor textEditor = new MarkdownEditor();
    private final TextArea codeArea = new TextArea("Code snippet (optional)");
    private final MarkdownEditor explanationEditor = new MarkdownEditor();
    private final ComboBox<Category> category = new ComboBox<>("Category");
    private final ComboBox<QuestionType> type = new ComboBox<>("Type");
    private final VerticalLayout optionsBox = new VerticalLayout();

    // Live preview — mirrors how the test screen will render this question.
    private final MarkdownArea questionPreview = new MarkdownArea();
    private final MarkdownArea explanationPreview = new MarkdownArea();

    /** UI ↔ Question coupling. Each row knows its option (null for newly-added). */
    private final List<OptionRow> rows = new ArrayList<>();

    private Question editing; // null = new question

    public AdminQuestionEditView(QuestionService service) {
        this.service = service;
        addClassName("admin-question-edit-view");
        setSizeFull();
        setPadding(true);

        category.setItems(Category.values());
        category.setItemLabelGenerator(Category::getDisplayName);

        type.setItems(QuestionType.values());
        type.setValue(QuestionType.THEORETICAL);

        textEditor.setLabel("Question text");
        textEditor.setMinHeight("110px");
        textEditor.setHelperText("Select text, then use the toolbar to format. Put runnable code in the box below.");
        textEditor.setValueChangeMode(ValueChangeMode.LAZY);
        textEditor.addValueChangeListener(e -> updatePreview());

        codeArea.setWidthFull();
        codeArea.setMinHeight("110px");
        codeArea.setHelperText("Rendered as a syntax-highlighted Java block. Leave empty for theoretical questions.");
        codeArea.setValueChangeMode(ValueChangeMode.LAZY);
        codeArea.addValueChangeListener(e -> updatePreview());

        explanationEditor.setLabel("Explanation");
        explanationEditor.setMinHeight("90px");
        explanationEditor.setHelperText("Shown after the test. Use the toolbar to format.");
        explanationEditor.setValueChangeMode(ValueChangeMode.LAZY);
        explanationEditor.addValueChangeListener(e -> updatePreview());

        Button addOpt = new Button("Add option", e -> addOptionRow(null));
        Button save   = new Button("Save", e -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancel = new Button("Cancel", e -> getUI().ifPresent(ui -> ui.navigate(AdminQuestionListView.class)));

        HorizontalLayout actionBar = new HorizontalLayout(save, cancel, addOpt);
        actionBar.addClassName("editor-actions");

        // Category + Type are stacked (each full width of the form column). Combo boxes have an
        // intrinsic min-width, so side-by-side they overflowed and bled into the preview pane.
        category.setWidthFull();
        type.setWidthFull();

        Span optionHint = new Span("Tick every correct option. Tick more than one to make it a "
                + "“select all that apply” question.");
        optionHint.addClassName("option-hint");

        // ── Left: editor form ──────────────────────────────────────────
        VerticalLayout form = new VerticalLayout(
                new H2("Question editor"),
                textEditor, codeArea,
                category, type,
                explanationEditor,
                new H2("Options"),
                optionHint,
                optionsBox,
                actionBar);
        form.setPadding(false);
        form.setWidthFull();
        form.addClassName("editor-form");

        // ── Right: live preview ────────────────────────────────────────
        VerticalLayout previewPane = new VerticalLayout();
        previewPane.addClassName("preview-pane");
        previewPane.setPadding(true);
        previewPane.add(new Span("LIVE PREVIEW"), questionPreview,
                new Hr(), new H3("Explanation"), explanationPreview);

        HorizontalLayout split = new HorizontalLayout(form, previewPane);
        split.setWidthFull();
        split.setSpacing(true);
        split.setFlexGrow(55, form);
        split.setFlexGrow(45, previewPane);
        add(split);
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Long id) {
        rows.clear();
        optionsBox.removeAll();
        if (id != null) {
            editing = service.findById(id);
            textEditor.setValue(Optional.ofNullable(editing.getText()).orElse(""));
            codeArea.setValue(Optional.ofNullable(editing.getCodeSnippet()).orElse(""));
            explanationEditor.setValue(Optional.ofNullable(editing.getExplanation()).orElse(""));
            category.setValue(editing.getCategory());
            type.setValue(editing.getType());
            editing.getOptions().forEach(this::addOptionRow);
        } else {
            editing = null;
            // Pre-seed 4 empty option rows to match the auto-test.online layout.
            for (int i = 0; i < 4; i++) addOptionRow(null);
        }
        updatePreview();
    }

    /** Rebuild both preview panels from the current field values. */
    private void updatePreview() {
        StringBuilder sb = new StringBuilder(textEditor.getValue() == null ? "" : textEditor.getValue());
        if (codeArea.getValue() != null && !codeArea.getValue().isBlank()) {
            sb.append("\n\n```java\n").append(codeArea.getValue()).append("\n```");
        }
        questionPreview.setMarkdown(sb.toString());
        explanationPreview.setMarkdown(explanationEditor.getValue());
    }

    private void addOptionRow(AnswerOption existing) {
        OptionRow row = new OptionRow(existing);
        rows.add(row);
        optionsBox.add(row);
    }

    private void save() {
        if (textEditor.isEmpty() || category.isEmpty() || type.isEmpty()) {
            Notify.error("Text, category and type are required");
            return;
        }
        if (rows.size() < 2) {
            Notify.error("A question needs at least two options");
            return;
        }
        if (rows.stream().anyMatch(r -> r.editor.isEmpty())) {
            Notify.error("All options need text");
            return;
        }
        // Reject duplicate option text — identical buttons with different feedback confuse users.
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (OptionRow r : rows) {
            if (!seen.add(r.editor.getValue().trim().toLowerCase())) {
                Notify.error("Options must be distinct (two have the same text)");
                return;
            }
        }
        long correctCount = rows.stream().filter(r -> r.correct.getValue()).count();
        if (correctCount < 1) {
            Notify.error("Mark at least one option correct");
            return;
        }
        // Mode is derived: more than one correct option ⇒ "select all that apply".
        boolean multi = correctCount > 1;

        Question q = (editing == null)
                ? new Question(textEditor.getValue(),
                               codeArea.isEmpty() ? null : codeArea.getValue(),
                               category.getValue(), type.getValue(), explanationEditor.getValue())
                : editing;

        q.setMultiSelect(multi);

        if (editing == null) {
            int pos = 0;
            for (OptionRow r : rows) {
                AnswerOption opt = q.addOption(r.editor.getValue(), r.correct.getValue());
                opt.setPosition(pos++);
            }
        } else {
            q.setText(textEditor.getValue());
            q.setCodeSnippet(codeArea.isEmpty() ? null : codeArea.getValue());
            q.setCategory(category.getValue());
            q.setType(type.getValue());
            q.setExplanation(explanationEditor.getValue());
            // Reconcile options in place: update/keep existing rows (PRESERVING their ids),
            // add new ones, delete only the removed ones. This avoids orphan-deleting every
            // option on a simple edit — which would invalidate historical TestResultDetail
            // selected-option ids that reference them.
            java.util.List<AnswerOption> keep = new java.util.ArrayList<>();
            int pos = 0;
            for (OptionRow r : rows) {
                AnswerOption opt;
                if (r.existing != null && q.getOptions().contains(r.existing)) {
                    opt = r.existing;
                    opt.setText(r.editor.getValue());
                    opt.setCorrect(r.correct.getValue());
                    opt.setPosition(pos);
                } else {
                    opt = q.addOption(r.editor.getValue(), r.correct.getValue());
                    opt.setPosition(pos);
                }
                keep.add(opt);
                pos++;
            }
            q.getOptions().removeIf(o -> !keep.contains(o)); // orphanRemoval deletes only these
        }

        service.save(q);
        Notify.success(multi ? "Saved (multiple-answer question)" : "Question saved");
        getUI().ifPresent(ui -> ui.navigate(AdminQuestionListView.class));
    }

    /** Inline editor row: compact Markdown editor + "correct?" checkbox + delete button. */
    private class OptionRow extends HorizontalLayout {
        final MarkdownEditor editor = new MarkdownEditor(true); // compact toolbar appears on focus
        final Checkbox correct = new Checkbox("Correct");
        final AnswerOption existing; // the persisted option this row maps to (null for new rows)

        OptionRow(AnswerOption existing) {
            this.existing = existing;
            addClassName("option-row");
            setWidthFull();
            // Top-align: when the editor's toolbar appears on focus the row grows downward,
            // so the Correct checkbox + delete stay put instead of drifting to the middle.
            setAlignItems(Alignment.START);
            editor.setMinHeight("44px");
            Button del = new Button("✕", e -> {
                rows.remove(this);
                optionsBox.remove(this);
            });
            del.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
            if (existing != null) {
                editor.setValue(existing.getText());
                correct.setValue(existing.isCorrect());
            }
            add(editor, correct, del);
            setFlexGrow(1, editor);
        }
    }
}
