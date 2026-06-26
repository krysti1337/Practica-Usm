package com.javatest.app.services;

import com.javatest.app.entities.AnswerOption;
import com.javatest.app.entities.Question;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.VaadinSessionScope;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Holds the active test for the logged-in user.
 * <p>
 * Scoped to the Vaadin session — survives view navigation, dies on logout, isolated per user.
 * Plain POJO state, no DB hits; persistence happens in {@link TestService#finishAndSave}.
 * <p>
 * Selections are a <i>set</i> per question so single- and multi-answer questions share one model:
 * single-answer simply holds a one-element set.
 * <p>
 * Plain collections are fine: Vaadin serialises all requests within a session behind the session
 * lock, so this scoped bean is never touched by two threads at once.
 */
@SpringComponent
@VaadinSessionScope
public class TestSession {

    private List<Question> questions = new ArrayList<>();
    private final Map<Long, Set<AnswerOption>> selectionsByQuestionId = new HashMap<>();
    private int currentIndex = 0;

    public void start(List<Question> qs) {
        this.questions = new ArrayList<>(qs);
        this.selectionsByQuestionId.clear();
        this.currentIndex = 0;
    }

    public boolean isActive() { return !questions.isEmpty(); }
    public List<Question> getQuestions() { return questions; }
    public int getCurrentIndex() { return currentIndex; }
    public int total() { return questions.size(); }

    public Question currentQuestion() {
        return questions.get(currentIndex);
    }

    /** Replace the whole selection for the current question (single-answer use). */
    public void setSingleAnswer(AnswerOption option) {
        Set<AnswerOption> set = new LinkedHashSet<>();
        set.add(option);
        selectionsByQuestionId.put(currentQuestion().getId(), set);
    }

    /** Persist a multi-answer selection set for the current question. */
    public void setMultiAnswer(Set<AnswerOption> options) {
        selectionsByQuestionId.put(currentQuestion().getId(), new LinkedHashSet<>(options));
    }

    public Set<AnswerOption> selectedFor(Question q) {
        return selectionsByQuestionId.getOrDefault(q.getId(), Set.of());
    }

    public boolean hasNext() { return currentIndex < questions.size() - 1; }
    public boolean isLast() { return currentIndex == questions.size() - 1; }
    public void next() { if (hasNext()) currentIndex++; }

    public Map<Long, Set<AnswerOption>> getSelections() { return selectionsByQuestionId; }

    public void clear() {
        questions.clear();
        selectionsByQuestionId.clear();
        currentIndex = 0;
    }
}
