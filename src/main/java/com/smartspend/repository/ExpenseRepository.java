package com.smartspend.repository;

import com.smartspend.model.Category;
import com.smartspend.model.Expense;
import com.smartspend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // All expenses for a user, newest first
    List<Expense> findByUserOrderByDateDesc(User user);

    // Last N expenses for dashboard recent transactions
    List<Expense> findTop15ByUserOrderByDateDesc(User user);

    // Expenses within a date range (for monthly reports)
    List<Expense> findByUserAndDateBetweenOrderByDateDesc(
            User user, LocalDate startDate, LocalDate endDate);

    // Total spent by a user in a date range (for budget tracking)
    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user = :user AND e.date BETWEEN :start AND :end")
    BigDecimal sumByUserAndDateBetween(
            @Param("user") User user,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    // Total spent by user in a specific category and date range
    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user = :user AND e.category = :category " +
           "AND e.date BETWEEN :start AND :end")
    BigDecimal sumByUserAndCategoryAndDateBetween(
            @Param("user") User user,
            @Param("category") Category category,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    // Monthly totals for the bar chart (last 6 months)
    @Query("SELECT FUNCTION('YEAR', e.date), FUNCTION('MONTH', e.date), SUM(e.amount) " +
           "FROM Expense e WHERE e.user = :user AND e.date >= :since " +
           "GROUP BY FUNCTION('YEAR', e.date), FUNCTION('MONTH', e.date) " +
           "ORDER BY FUNCTION('YEAR', e.date), FUNCTION('MONTH', e.date)")
    List<Object[]> getMonthlyTotals(
            @Param("user") User user,
            @Param("since") LocalDate since);

    // All expenses for admin reports
    List<Expense> findAllByOrderByDateDesc();
}
