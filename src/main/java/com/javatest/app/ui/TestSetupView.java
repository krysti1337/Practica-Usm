package com.javatest.app.ui;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.Question;
import com.javatest.app.services.QuestionService;
import com.javatest.app.services.TestSession;
import com.javatest.app.ui.component.Notify;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Route(value = "test/setup", layout = MainLayout.class)
@PageTitle("Start test | Java Trainer")
@PermitAll
public class TestSetupView extends VerticalLayout {

    public TestSetupView(QuestionService questions, TestSession session) {
        addClassName("test-setup-view");
        setPadding(true);
        setSpacing(false);
        setMaxWidth("620px");
        getStyle().set("margin", "0 auto");

        H2 title = new H2("Start a new test");
        Paragraph sub = new Paragraph("Choose your categories and how many questions to practice.");
        sub.addClassName("view-subtitle");

        Div card = new Div();
        card.addClassName("setup-card");

        CheckboxGroup<Category> categoryPicker = new CheckboxGroup<>();
        categoryPicker.setLabel("Categories");
        categoryPicker.setItems(Category.values());
        categoryPicker.setItemLabelGenerator(Category::getDisplayName);
        categoryPicker.select(Category.values()); // default = all

        IntegerField count = new IntegerField("Number of questions");
        count.setMin(1);
        count.setMax(50);
        count.setStepButtonsVisible(true);
        count.setValue(10);
        count.setWidth("220px");

        Button start = new Button("Start test");
        start.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        start.addClassName("setup-start");
        start.addClickListener(e -> {
            Set<Category> chosen = categoryPicker.getValue();
            if (chosen.isEmpty()) {
                Notify.error("Pick at least one category");
                return;
            }
            // IntegerField returns null if the field is cleared — guard before unboxing.
            Integer howMany = count.getValue();
            if (howMany == null || howMany < 1) {
                Notify.error("Enter how many questions (1–50)");
                return;
            }
            List<Question> picked = questions.pickRandomBatch(EnumSet.copyOf(chosen), howMany);
            if (picked.isEmpty()) {
                Notify.error("No questions found for the selected categories");
                return;
            }
            session.start(picked);
            getUI().ifPresent(ui -> ui.navigate(TestTakingView.class));
        });

        card.add(categoryPicker, count, start);
        add(title, sub, card);
    }
}
