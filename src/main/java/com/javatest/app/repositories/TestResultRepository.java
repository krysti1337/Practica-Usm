package com.javatest.app.repositories;

import com.javatest.app.entities.TestResult;
import com.javatest.app.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestResultRepository extends JpaRepository<TestResult, Long> {

    List<TestResult> findByUserOrderByStartedAtDesc(User user);

    /** Owner-scoped lookup — used to prevent IDOR when opening a result by URL id. */
    Optional<TestResult> findByIdAndUser_EmailIgnoreCase(Long id, String email);
}
