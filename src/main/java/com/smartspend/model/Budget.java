package com.smartspend.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Budget — represents a spending limit set by a user for a specific month.
 *
 * If category is NULL → it's the user's overall monthly budget.
 * If category is set → it's a per-category budget for that month.
 *
 * Example: user sets ₹15,000 overall for March 2025
 *          user sets ₹3,000 for Food in March 2025
 */
@Entity
@Table(name = "budgets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // null = overall monthly budget
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    // Stored as a string "2025-03" in DB; YearMonth maps via converter
    @Column(nullable = false)
    private String month; // Format: "YYYY-MM", e.g. "2025-03"

    // Helper methods to work with YearMonth
    public YearMonth getYearMonth() {
        return YearMonth.parse(this.month);
    }

    public void setYearMonth(YearMonth yearMonth) {
        this.month = yearMonth.toString();
    }
}
