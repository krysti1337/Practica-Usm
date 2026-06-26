package com.javatest.app.services;

import com.javatest.app.entities.Category;
import com.javatest.app.entities.TestResult;
import com.javatest.app.entities.User;
import com.javatest.app.repositories.TestResultDetailRepository;
import com.javatest.app.repositories.TestResultRepository;
import com.javatest.app.repositories.UserRepository;
import com.javatest.app.util.Percentages;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class StatisticsService {

    private final TestResultRepository results;
    private final TestResultDetailRepository details;
    private final UserRepository users;

    public StatisticsService(TestResultRepository results,
                             TestResultDetailRepository details,
                             UserRepository users) {
        this.results = results;
        this.details = details;
        this.users = users;
    }

    public record OverallStats(long correct, long total) {
        public long incorrect() { return total - correct; }
        public double percent() { return Percentages.percent(correct, total); }
    }

    public record CategoryStats(Category category, long correct, long total) {
        public long incorrect() { return total - correct; }
        public double percent() { return Percentages.percent(correct, total); }
    }

    private User requireUser(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not in DB: " + email));
    }

    @Transactional(readOnly = true)
    public OverallStats overall(String userEmail) {
        User user = requireUser(userEmail);
        List<Object[]> rows = details.aggregateOverall(user);
        // Aggregate query always returns exactly one row (no GROUP BY).
        // When no detail rows exist yet, SUM is null → coerce to 0.
        if (rows.isEmpty()) return new OverallStats(0, 0);
        Object[] row = rows.get(0);
        long correct = row[0] == null ? 0 : ((Number) row[0]).longValue();
        long total   = row[1] == null ? 0 : ((Number) row[1]).longValue();
        return new OverallStats(correct, total);
    }

    @Transactional(readOnly = true)
    public Map<Category, CategoryStats> byCategory(String userEmail) {
        User user = requireUser(userEmail);
        Map<Category, CategoryStats> out = new EnumMap<>(Category.class);
        for (Category c : Category.values()) {
            out.put(c, new CategoryStats(c, 0, 0)); // ensure every category appears, even if empty
        }
        for (Object[] row : details.aggregateByCategory(user)) {
            Category cat = (Category) row[0];
            long correct = row[1] == null ? 0 : ((Number) row[1]).longValue();
            long total   = row[2] == null ? 0 : ((Number) row[2]).longValue();
            out.put(cat, new CategoryStats(cat, correct, total));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<TestResult> history(String userEmail) {
        return results.findByUserOrderByStartedAtDesc(requireUser(userEmail));
    }
}
