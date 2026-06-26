package com.javatest.app.ui.admin;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.Question;
import com.javatest.app.entities.QuestionType;
import com.javatest.app.services.QuestionService;
import com.javatest.app.ui.MainLayout;
import com.javatest.app.ui.component.Notify;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@Route(value = "admin/questions", layout = MainLayout.class)
@PageTitle("Admin: questions | Java Trainer")
@RolesAllowed("ROLE_ADMIN")
public class AdminQuestionListView extends VerticalLayout {

    private static final int PAGE_SIZE = 12;

    private final QuestionService service;
    private final Grid<Question> grid = new Grid<>(Question.class, false);

    private final TextField search = new TextField();
    private final ComboBox<Category> catFilter = new ComboBox<>();
    private final ComboBox<QuestionType> typeFilter = new ComboBox<>();

    private final Button prev = new Button("‹ Prev");
    private final Button next = new Button("Next ›");
    private final Span pageLabel = new Span();
    private final Span countLabel = new Span();

    private int page = 0;

    public AdminQuestionListView(QuestionService service) {
        this.service = service;
        addClassName("admin-list-view");
        setSizeFull();
        setPadding(true);
        setSpacing(false);

        // ── Header ──────────────────────────────────────────────────────
        H2 title = new H2("Question bank");
        Paragraph sub = new Paragraph("Search, filter and manage the questions shown in tests.");
        sub.addClassName("view-subtitle");
        Button addNew = new Button("New question",
                e -> getUI().ifPresent(ui -> ui.navigate(AdminQuestionEditView.class)));
        addNew.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Div titleBlock = new Div(title, sub);
        HorizontalLayout header = new HorizontalLayout(titleBlock, addNew);
        header.addClassName("view-header");
        header.setWidthFull();
        header.setAlignItems(HorizontalLayout.Alignment.START);
        header.setJustifyContentMode(HorizontalLayout.JustifyContentMode.BETWEEN);
        add(header);

        // ── Filter bar ────────────────────────────────────────────────────
        search.setPlaceholder("Search question text…");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(250);
        search.setWidth("280px");

        catFilter.setPlaceholder("All categories");
        catFilter.setItems(Category.values());
        catFilter.setItemLabelGenerator(Category::getDisplayName);
        catFilter.setClearButtonVisible(true);

        typeFilter.setPlaceholder("All types");
        typeFilter.setItems(QuestionType.values());
        typeFilter.setClearButtonVisible(true);

        FlexLayout filters = new FlexLayout(search, catFilter, typeFilter);
        filters.addClassName("filter-bar");
        filters.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        add(filters);

        // ── Grid ──────────────────────────────────────────────────────────
        grid.addColumn(Question::getId).setHeader("ID").setWidth("70px").setFlexGrow(0);
        grid.addColumn(q -> q.getCategory().getDisplayName()).setHeader("Category").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Question::getType).setHeader("Type").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(new ComponentRenderer<>(q -> {
            Span chip = new Span(q.isMultiSelect() ? "Multi" : "Single");
            chip.addClassNames("mode-badge", q.isMultiSelect() ? "mode-multi" : "mode-single");
            return chip;
        })).setHeader("Mode").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(q -> plain(q.getText())).setHeader("Question").setFlexGrow(1);
        grid.addColumn(new ComponentRenderer<>(q -> {
            Button edit = new Button("Edit", e ->
                    getUI().ifPresent(ui -> ui.navigate(AdminQuestionEditView.class, q.getId())));
            edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            Button del = new Button("Delete", e -> confirmDelete(q));
            del.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
            HorizontalLayout actions = new HorizontalLayout(edit, del);
            actions.setSpacing(false);
            actions.addClassName("row-actions");
            return actions;
        })).setHeader("").setAutoWidth(true).setFlexGrow(0);
        grid.setAllRowsVisible(true);
        grid.addClassName("question-grid");
        add(grid);

        // ── Pagination footer ──────────────────────────────────────────────
        prev.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        next.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        prev.addClickListener(e -> { if (page > 0) { page--; refresh(); } });
        next.addClickListener(e -> { page++; refresh(); });
        pageLabel.addClassName("page-label");
        countLabel.addClassName("count-label");
        HorizontalLayout pager = new HorizontalLayout(countLabel, prev, pageLabel, next);
        pager.addClassName("pager");
        pager.setWidthFull();
        pager.setAlignItems(HorizontalLayout.Alignment.CENTER);
        add(pager);

        search.addValueChangeListener(e -> { page = 0; refresh(); });
        catFilter.addValueChangeListener(e -> { page = 0; refresh(); });
        typeFilter.addValueChangeListener(e -> { page = 0; refresh(); });

        refresh();
    }

    /** Server-side filter + pagination — fetches only the visible page from the DB. */
    private void refresh() {
        if (page < 0) page = 0;
        Page<Question> result = service.search(catFilter.getValue(), typeFilter.getValue(),
                search.getValue(), PageRequest.of(page, PAGE_SIZE, Sort.by("id")));

        // If filters shrank the result below the current page, clamp and refetch.
        if (page > 0 && page >= result.getTotalPages()) {
            page = Math.max(0, result.getTotalPages() - 1);
            result = service.search(catFilter.getValue(), typeFilter.getValue(),
                    search.getValue(), PageRequest.of(page, PAGE_SIZE, Sort.by("id")));
        }

        grid.setItems(result.getContent());
        long total = result.getTotalElements();
        int pages = Math.max(1, result.getTotalPages());
        countLabel.setText(total + (total == 1 ? " question" : " questions"));
        pageLabel.setText("Page " + (page + 1) + " of " + pages);
        prev.setEnabled(page > 0);
        next.setEnabled(page < pages - 1);
    }

    private String plain(String text) {
        if (text == null) return "";
        // strip the most common inline markdown so the grid preview reads cleanly
        String s = text.replaceAll("[`*_~]", "").replaceAll("<[^>]+>", "");
        return s.length() > 90 ? s.substring(0, 90) + "…" : s;
    }

    private void confirmDelete(Question q) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete question?");
        dialog.setText("This will permanently remove question #" + q.getId() + ".");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            service.delete(q.getId());
            Notify.success("Question deleted");
            refresh();
        });
        dialog.open();
    }
}
