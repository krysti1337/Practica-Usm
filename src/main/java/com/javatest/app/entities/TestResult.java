package com.javatest.app.entities;

import com.javatest.app.util.Percentages;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "test_results", indexes = @Index(name = "idx_test_results_user", columnList = "user_id"))
public class TestResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @OneToMany(mappedBy = "testResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @BatchSize(size = 64) // batch detail loads when rendering a result
    private List<TestResultDetail> details = new ArrayList<>();

    protected TestResult() {}

    public TestResult(User user) {
        this.user = user;
        this.startedAt = Instant.now();
    }

    public void addDetail(TestResultDetail d) {
        details.add(d);
    }

    public int getIncorrectCount() {
        return totalQuestions - correctCount;
    }

    public double getScorePercent() {
        return Percentages.percent(correctCount, totalQuestions);
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }
    public List<TestResultDetail> getDetails() { return details; }
}
