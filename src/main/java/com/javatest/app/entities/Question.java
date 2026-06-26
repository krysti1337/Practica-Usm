package com.javatest.app.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions", indexes = {
        @Index(name = "idx_questions_category", columnList = "category"),
        @Index(name = "idx_questions_type", columnList = "type")
})
@BatchSize(size = 64) // batch lazy Question proxies (e.g. TestResultDetail.question) to avoid N+1
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Main question text (prose). For CODE_OUTPUT it's usually "What does this print?". */
    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    /** Optional code snippet shown in a monospaced block. Null for purely theoretical questions. */
    @Lob
    @Column(name = "code_snippet", columnDefinition = "TEXT")
    private String codeSnippet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QuestionType type;

    /** Shown on the result screen after the test. */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String explanation;

    /**
     * When true the question has more than one correct option and the user must select
     * ALL of them ("select all that apply"). When false exactly one option is correct.
     * Stored explicitly (not derived from the option count) so the test UI can announce
     * the mode up front without leaking how many answers are correct.
     */
    @Column(name = "multi_select", nullable = false)
    private boolean multiSelect = false;

    /**
     * Owned options. Cascade ALL + orphanRemoval so the admin form can edit options
     * inline and have JPA take care of deletes.
     */
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("position ASC")
    @BatchSize(size = 64) // batch option loads to avoid N+1 when reading many questions
    private List<AnswerOption> options = new ArrayList<>();

    protected Question() {}

    public Question(String text, String codeSnippet, Category category, QuestionType type, String explanation) {
        this.text = text;
        this.codeSnippet = codeSnippet;
        this.category = category;
        this.type = type;
        this.explanation = explanation;
    }

    /** Convenience: keeps both sides of the relationship consistent. */
    public AnswerOption addOption(String optionText, boolean correct) {
        AnswerOption opt = new AnswerOption(this, optionText, correct, options.size());
        options.add(opt);
        return opt;
    }

    public Long getId() { return id; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getCodeSnippet() { return codeSnippet; }
    public void setCodeSnippet(String codeSnippet) { this.codeSnippet = codeSnippet; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public QuestionType getType() { return type; }
    public void setType(QuestionType type) { this.type = type; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public boolean isMultiSelect() { return multiSelect; }
    public void setMultiSelect(boolean multiSelect) { this.multiSelect = multiSelect; }
    public List<AnswerOption> getOptions() { return options; }

    /** Ids of the options flagged correct — the answer key. */
    public java.util.Set<Long> correctOptionIds() {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        for (AnswerOption o : options) if (o.isCorrect()) ids.add(o.getId());
        return ids;
    }
}
