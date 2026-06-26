package com.javatest.app.services;

import com.javatest.app.entities.*;
import com.javatest.app.repositories.QuestionRepository;
import com.javatest.app.repositories.TestResultRepository;
import com.javatest.app.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TestService {

    private final TestResultRepository results;
    private final UserRepository users;
    private final QuestionRepository questions;

    public TestService(TestResultRepository results, UserRepository users, QuestionRepository questions) {
        this.results = results;
        this.users = users;
        this.questions = questions;
    }

    /**
     * Persists the test attempt with all answer details. Called once at the end of a test.
     * <p>
     * The answer key is re-read from the DB inside this transaction (not taken from the
     * detached session-held {@link Question} objects), so scoring uses authoritative,
     * managed data and never risks a LazyInitializationException.
     * <p>
     * An answer is correct when the set of selected option ids <b>exactly equals</b> the set
     * of correct option ids — the same rule for single- and multi-answer questions.
     */
    @Transactional
    public TestResult finishAndSave(String userEmail,
                                    List<Question> sessionQuestions,
                                    Map<Long, Set<AnswerOption>> selectionsByQuestionId) {

        User user = users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not in DB: " + userEmail));

        TestResult tr = new TestResult(user);
        tr.setTotalQuestions(sessionQuestions.size());

        int correct = 0;
        for (Question sessionQ : sessionQuestions) {
            Long qId = sessionQ.getId();
            // Reload the authoritative question + answer key within this transaction.
            Question q = questions.findById(qId)
                    .orElseThrow(() -> new IllegalStateException("Question vanished mid-test: " + qId));

            Set<Long> selectedIds = selectionsByQuestionId.getOrDefault(qId, Set.of())
                    .stream().map(AnswerOption::getId).collect(Collectors.toSet());
            Set<Long> correctIds = q.correctOptionIds();

            boolean isCorrect = !selectedIds.isEmpty() && selectedIds.equals(correctIds);
            if (isCorrect) correct++;
            tr.addDetail(new TestResultDetail(tr, q, selectedIds, isCorrect));
        }
        tr.setCorrectCount(correct);
        tr.setFinishedAt(Instant.now());

        return results.save(tr);
    }

    /**
     * Load a result for display, scoped to its owner (prevents IDOR). Admins may load any.
     * Returns empty when the id doesn't exist or isn't owned by the user — the caller renders
     * a graceful "not found" instead of leaking another user's data.
     */
    @Transactional(readOnly = true)
    public Optional<TestResult> loadForUser(Long id, String userEmail, boolean adminOverride) {
        Optional<TestResult> found = adminOverride
                ? results.findById(id)
                : results.findByIdAndUser_EmailIgnoreCase(id, userEmail);
        found.ifPresent(this::initLazy);
        return found;
    }

    /** Pull the lazy associations needed by the result view (batched via {@code @BatchSize}). */
    private void initLazy(TestResult tr) {
        tr.getDetails().forEach(d -> {
            d.getQuestion().getText();
            d.getQuestion().getOptions().size();
            d.getSelectedOptionIds().size();
        });
    }
}
