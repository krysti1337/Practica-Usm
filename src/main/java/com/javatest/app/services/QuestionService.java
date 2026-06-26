package com.javatest.app.services;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.Question;
import com.javatest.app.entities.QuestionType;
import com.javatest.app.repositories.QuestionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
public class QuestionService {

    private final QuestionRepository questions;

    public QuestionService(QuestionRepository questions) {
        this.questions = questions;
    }

    /**
     * Random batch across the chosen categories. Pulls matching rows, shuffles in-memory,
     * slices. Portable across H2/PostgreSQL and fine for typical question-bank sizes;
     * option loads are batched via {@code @BatchSize}. Returns what exists if the pool is
     * smaller than {@code count}.
     */
    @Transactional(readOnly = true)
    public List<Question> pickRandomBatch(Set<Category> categories, int count) {
        if (categories == null || categories.isEmpty()) return List.of();
        List<Question> pool = new ArrayList<>(questions.findByCategoryIn(categories));
        // Force-init options inside the tx so the UI thread reads them lazily-free (batched).
        pool.forEach(q -> q.getOptions().size());
        Collections.shuffle(pool);
        return pool.subList(0, Math.min(count, pool.size()));
    }

    /** Paged, filtered search for the admin list — fetches a single page from the DB. */
    @Transactional(readOnly = true)
    public Page<Question> search(Category category, QuestionType type, String text, Pageable pageable) {
        String t = (text == null || text.isBlank()) ? null : text.trim();
        return questions.search(category, type, t, pageable);
    }

    public Question save(Question q) { return questions.save(q); }

    public void delete(Long id) { questions.deleteById(id); }

    @Transactional(readOnly = true)
    public Question findById(Long id) {
        Question q = questions.findById(id)
                .orElseThrow(() -> new java.util.NoSuchElementException("Question not found: " + id));
        q.getOptions().size();
        return q;
    }
}
