package com.javatest.app.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "test_result_details", indexes = {
        @Index(name = "idx_trd_test", columnList = "test_result_id"),
        @Index(name = "idx_trd_category", columnList = "category")
})
public class TestResultDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "test_result_id", nullable = false)
    private TestResult testResult;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    /**
     * Ids of the options the user selected. One element for single-answer questions,
     * several for multi-select. Empty if skipped. Stored as ids (not a relationship)
     * because we only need them to re-render the user's choices on the result screen.
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "trd_selected_options", joinColumns = @JoinColumn(name = "detail_id"))
    @Column(name = "option_id")
    @BatchSize(size = 64) // batch the per-detail selected-id loads on the result screen
    private Set<Long> selectedOptionIds = new HashSet<>();

    @Column(nullable = false)
    private boolean correct;

    /**
     * Denormalized snapshot of the question's category at the time the test ran.
     * Why: lets StatisticsService aggregate by category in one SQL query without joining questions,
     * and keeps history stable if a question is later recategorized.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Category category;

    protected TestResultDetail() {}

    public TestResultDetail(TestResult testResult, Question question, Set<Long> selectedOptionIds, boolean correct) {
        this.testResult = testResult;
        this.question = question;
        this.selectedOptionIds = selectedOptionIds == null ? new HashSet<>() : new HashSet<>(selectedOptionIds);
        this.correct = correct;
        this.category = question.getCategory();
    }

    public Long getId() { return id; }
    public TestResult getTestResult() { return testResult; }
    public Question getQuestion() { return question; }
    public Set<Long> getSelectedOptionIds() { return selectedOptionIds; }
    public boolean wasSelected(AnswerOption option) { return selectedOptionIds.contains(option.getId()); }
    public boolean isCorrect() { return correct; }
    public Category getCategory() { return category; }
}
