package com.smartspend.service;

import com.smartspend.dto.ExpenseDto.*;
import com.smartspend.model.Category;
import com.smartspend.model.Expense;
import com.smartspend.model.User;
import com.smartspend.repository.CategoryRepository;
import com.smartspend.repository.ExpenseRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ExpenseService — handles all expense-related business logic.
 *
 * IMPORTANT: Every method that touches data MUST filter by the logged-in user.
 * Users should NEVER be able to see or modify another user's expenses.
 */
@Service
@Transactional
public class ExpenseService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    // ============================================================
    // CREATE
    // ============================================================

    public Expense addExpense(ExpenseRequest request, User user) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found."));

        // Security check: ensure the category belongs to this user or is predefined
        if (category.getUser() != null && !category.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied: category does not belong to you.");
        }

        Expense expense = Expense.builder()
                .user(user)
                .amount(request.getAmount())
                .category(category)
                .description(request.getDescription())
                .date(request.getDate())
                .build();

        return expenseRepository.save(expense);
    }

    // ============================================================
    // READ
    // ============================================================

    public List<Expense> getAllExpenses(User user) {
        return expenseRepository.findByUserOrderByDateDesc(user);
    }

    public List<Expense> getRecentExpenses(User user) {
        return expenseRepository.findTop15ByUserOrderByDateDesc(user);
    }

    public Expense getExpenseById(Long id, User user) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found."));

        // Security: ensure this expense belongs to the requesting user
        if (!expense.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied.");
        }
        return expense;
    }

    // ============================================================
    // UPDATE
    // ============================================================

    public Expense updateExpense(Long id, ExpenseRequest request, User user) {
        Expense expense = getExpenseById(id, user); // also checks ownership

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found."));

        expense.setAmount(request.getAmount());
        expense.setCategory(category);
        expense.setDescription(request.getDescription());
        expense.setDate(request.getDate());

        return expenseRepository.save(expense);
    }

    // ============================================================
    // DELETE
    // ============================================================

    public void deleteExpense(Long id, User user) {
        Expense expense = getExpenseById(id, user); // also checks ownership
        expenseRepository.delete(expense);
    }

    // ============================================================
    // CSV IMPORT
    // ============================================================

    /**
     * Parses a CSV file and imports all valid rows as expenses.
     *
     * Expected CSV format (with header row):
     *   date,amount,category,description
     *   2025-03-01,500.00,Food,Lunch at restaurant
     *   2025-03-02,1200.00,Transport,Monthly bus pass
     *
     * Rows with errors are skipped and reported back.
     */
    public List<String> importFromCsv(MultipartFile file, User user) throws IOException {
        List<String> errors = new ArrayList<>();
        int successCount = 0;

        try (
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
            CSVParser csvParser = new CSVParser(reader,
                CSVFormat.DEFAULT.withFirstRecordAsHeader().withIgnoreHeaderCase().withTrim())
        ) {
            List<Category> availableCategories = categoryRepository.findAllAvailableForUser(user);

            for (CSVRecord record : csvParser) {
                try {
                    String dateStr = record.get("date");
                    String amountStr = record.get("amount");
                    String categoryName = record.get("category");
                    String description = record.isMapped("description") ? record.get("description") : "";

                    LocalDate date = LocalDate.parse(dateStr.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
                    BigDecimal amount = new BigDecimal(amountStr.trim());

                    // Find matching category (case-insensitive)
                    Category category = availableCategories.stream()
                            .filter(c -> c.getName().equalsIgnoreCase(categoryName.trim()))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException(
                                "Unknown category: '" + categoryName + "'"));

                    Expense expense = Expense.builder()
                            .user(user)
                            .amount(amount)
                            .category(category)
                            .description(description)
                            .date(date)
                            .build();

                    expenseRepository.save(expense);
                    successCount++;

                } catch (Exception e) {
                    errors.add("Row " + record.getRecordNumber() + ": " + e.getMessage());
                }
            }
        }

        errors.add(0, "✅ Successfully imported " + successCount + " expense(s).");
        return errors;
    }

    // ============================================================
    // CSV EXPORT
    // ============================================================

    /**
     * Exports all of the user's expenses as a CSV byte array.
     * The caller writes this to the HTTP response for download.
     */
    public byte[] exportToCsv(User user) throws IOException {
        List<Expense> expenses = expenseRepository.findByUserOrderByDateDesc(user);

        StringWriter sw = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(sw,
                CSVFormat.DEFAULT.withHeader("date", "amount", "category", "description"))) {

            for (Expense e : expenses) {
                printer.printRecord(
                        e.getDate(),
                        e.getAmount(),
                        e.getCategory().getName(),
                        e.getDescription() != null ? e.getDescription() : ""
                );
            }
        }

        return sw.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ============================================================
    // MONTHLY DATA (for dashboard chart)
    // ============================================================

    /**
     * Returns monthly totals for the last 6 months as a list of Object arrays:
     * [year (int), month (int), total (BigDecimal)]
     */
    public List<Object[]> getMonthlyTotals(User user) {
        LocalDate since = LocalDate.now().minusMonths(5).withDayOfMonth(1);
        return expenseRepository.getMonthlyTotals(user, since);
    }
}
