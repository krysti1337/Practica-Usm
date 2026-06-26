package com.javatest.app.repositories;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.TestResultDetail;
import com.javatest.app.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TestResultDetailRepository extends JpaRepository<TestResultDetail, Long> {

    /**
     * Aggregate (correct,total) per category for one user, computed in SQL — avoids loading
     * every detail row into memory just to count.
     * Returns Object[]{Category, Long correct, Long total}.
     */
    @Query("""
            SELECT d.category,
                   SUM(CASE WHEN d.correct = true THEN 1 ELSE 0 END),
                   COUNT(d)
              FROM TestResultDetail d
             WHERE d.testResult.user = :user
             GROUP BY d.category
            """)
    List<Object[]> aggregateByCategory(@Param("user") User user);

    /**
     * Overall (correct, total) for one user. Returned as a single-element list
     * containing one Object[]{correctSum, total} — using List<Object[]> avoids
     * a Hibernate/Spring Data quirk where returning Object[] for a multi-select
     * aggregate gets wrapped one extra level.
     */
    @Query("""
            SELECT SUM(CASE WHEN d.correct = true THEN 1 ELSE 0 END),
                   COUNT(d)
              FROM TestResultDetail d
             WHERE d.testResult.user = :user
            """)
    List<Object[]> aggregateOverall(@Param("user") User user);

    long countByTestResultUserAndCategory(User user, Category category);
}
