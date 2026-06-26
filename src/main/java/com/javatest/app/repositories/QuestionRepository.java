package com.javatest.app.repositories;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.Question;
import com.javatest.app.entities.QuestionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByCategoryIn(Collection<Category> categories);

    /**
     * Paged admin search with optional category/type/text filters (any may be null).
     * Pushes filtering + pagination to the DB so the list view fetches only one page
     * (instead of loading every question + its options into memory on each keystroke).
     */
    @Query("""
            SELECT q FROM Question q
             WHERE (:category IS NULL OR q.category = :category)
               AND (:type IS NULL OR q.type = :type)
               AND (:text IS NULL OR LOWER(CAST(q.text AS string)) LIKE LOWER(CONCAT('%', :text, '%')))
            """)
    Page<Question> search(@Param("category") Category category,
                          @Param("type") QuestionType type,
                          @Param("text") String text,
                          Pageable pageable);
}
