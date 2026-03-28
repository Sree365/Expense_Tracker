package com.smartspend.service;

import com.smartspend.dto.BudgetDto.*;
import com.smartspend.model.Budget;
import com.smartspend.model.Category;
import com.smartspend.model.User;
import com.smartspend.repository.BudgetRepository;
import com.smartspend.repository.CategoryRepository;
import com.smartspend.repository.ExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * BudgetService — manages monthly budget goals.
 *
 * A user can have:
 * - One overall monthly budget (category = null)
 * - Multiple per-category budgets (e.g. ₹3000 for Food in March)
 *
 * This service also calculates "how much has been spent vs the budget"
 * to show progress bars on the budget page.
 */
@Service
@Transactional
public class BudgetService {

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    /**
     * Sets (or updates) a budget for the user.
     * If a budget already exists for that user+month+category, it updates it.
     * Otherwise, it creates a new one.
     */
    public Budget setBudget(BudgetRequest request, User user) {
        String month = request.getMonth();

        Optional<Budget> existing;

        if (request.getCategoryId() == null) {
            // Setting the overall monthly budget
            existing = budgetRepository.findByUserAndMonthAndCategoryIsNull(user, month);
        } else {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new RuntimeException("Category not found."));
            existing = budgetRepository.findByUserAndMonthAndCategory(user, month, category);
        }

        Budget budget;
        if (existing.isPresent()) {
            budget = existing.get();
            budget.setAmount(request.getAmount());
        } else {
            budget = new Budget();
            budget.setUser(user);
            budget.setAmount(request.getAmount());
            budget.setMonth(month);

            if (request.getCategoryId() != null) {
                Category category = categoryRepository.findById(request.getCategoryId())
                        .orElseThrow(() -> new RuntimeException("Category not found."));
                budget.setCategory(category);
            }
        }

        return budgetRepository.save(budget);
    }

    /**
     * Deletes a budget by ID (only if it belongs to the user).
     */
    public void deleteBudget(Long budgetId, User user) {
        Budget budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new RuntimeException("Budget not found."));

        if (!budget.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied.");
        }

        budgetRepository.delete(budget);
    }

    /**
     * Returns all budgets for a user in the current month,
     * enriched with how much has been spent (for progress display).
     */
    public List<BudgetResponse> getBudgetsWithProgress(User user, String month) {
        List<Budget> budgets = budgetRepository.findByUserAndMonth(user, month);
        List<BudgetResponse> responses = new ArrayList<>();

        YearMonth yearMonth = YearMonth.parse(month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        for (Budget budget : budgets) {
            BigDecimal spent;

            if (budget.getCategory() == null) {
                // Overall budget: sum ALL expenses this month
                spent = expenseRepository.sumByUserAndDateBetween(user, start, end);
            } else {
                // Per-category: sum only that category's expenses this month
                spent = expenseRepository.sumByUserAndCategoryAndDateBetween(
                        user, budget.getCategory(), start, end);
            }

            BudgetResponse response = new BudgetResponse();
            response.setId(budget.getId());
            response.setAmount(budget.getAmount());
            response.setSpent(spent);
            response.setMonth(budget.getMonth());

            if (budget.getCategory() != null) {
                response.setCategoryId(budget.getCategory().getId());
                response.setCategoryName(budget.getCategory().getName());
            } else {
                response.setCategoryName("Overall Monthly Budget");
            }

            // Calculate percentage spent (cap at 100 for display purposes)
            if (budget.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                double pct = spent.divide(budget.getAmount(), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue();
                response.setPercentage(Math.min(pct, 100.0));
            }

            responses.add(response);
        }

        return responses;
    }

    /** Returns all budgets for a user across all months */
    public List<Budget> getAllBudgets(User user) {
        return budgetRepository.findByUser(user);
    }
}
