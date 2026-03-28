package com.smartspend.repository;

import com.smartspend.model.Budget;
import com.smartspend.model.Category;
import com.smartspend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BudgetRepository extends JpaRepository<Budget, Long> {

    // All budgets for a user in a given month (format: "YYYY-MM")
    List<Budget> findByUserAndMonth(User user, String month);

    // Get the overall budget (no category) for a user + month
    Optional<Budget> findByUserAndMonthAndCategoryIsNull(User user, String month);

    // Get a per-category budget for a user + month + category
    Optional<Budget> findByUserAndMonthAndCategory(User user, String month, Category category);

    // All budgets for a user (for budget management page)
    List<Budget> findByUser(User user);
}
