package com.smartspend.controller;

import com.smartspend.dto.ExpenseDto.*;
import com.smartspend.model.Expense;
import com.smartspend.model.User;
import com.smartspend.service.AuthService;
import com.smartspend.service.CategoryService;
import com.smartspend.service.ExpenseService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

/**
 * ExpenseController — handles all expense-related web pages and actions.
 *
 * @AuthenticationPrincipal UserDetails userDetails — Spring Security injects the
 * currently logged-in user here. We use it to look up the full User entity
 * from the database, which we need for filtering data by user.
 */
@Controller
@RequestMapping("/expenses")
public class ExpenseController {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private AuthService authService;

    // ============================================================
    // LIST ALL EXPENSES
    // ============================================================

    @GetMapping
    public String listExpenses(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());
        List<Expense> expenses = expenseService.getAllExpenses(user);
        List<?> categories = categoryService.getAvailableCategories(user);

        model.addAttribute("expenses", expenses);
        model.addAttribute("categories", categories);
        model.addAttribute("expenseRequest", new ExpenseRequest());
        model.addAttribute("userCategories", categoryService.getUserCategories(user));

        return "expenses"; // → templates/expenses.html
    }

    // ============================================================
    // ADD EXPENSE
    // ============================================================

    @PostMapping("/add")
    public String addExpense(
            @Valid @ModelAttribute("expenseRequest") ExpenseRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        if (bindingResult.hasErrors()) {
            model.addAttribute("expenses", expenseService.getAllExpenses(user));
            model.addAttribute("categories", categoryService.getAvailableCategories(user));
            model.addAttribute("userCategories", categoryService.getUserCategories(user));
            return "expenses";
        }

        try {
            expenseService.addExpense(request, user);
            redirectAttributes.addFlashAttribute("success", "Expense added successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/expenses";
    }

    // ============================================================
    // EDIT EXPENSE (show form)
    // ============================================================

    @GetMapping("/edit/{id}")
    public String editExpensePage(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());
        Expense expense = expenseService.getExpenseById(id, user);

        ExpenseRequest request = new ExpenseRequest();
        request.setAmount(expense.getAmount());
        request.setCategoryId(expense.getCategory().getId());
        request.setDescription(expense.getDescription());
        request.setDate(expense.getDate());

        model.addAttribute("expenseRequest", request);
        model.addAttribute("expenseId", id);
        model.addAttribute("categories", categoryService.getAvailableCategories(user));

        return "expense-edit"; // → templates/expense-edit.html
    }

    // ============================================================
    // UPDATE EXPENSE
    // ============================================================

    @PostMapping("/edit/{id}")
    public String updateExpense(
            @PathVariable Long id,
            @Valid @ModelAttribute("expenseRequest") ExpenseRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        if (bindingResult.hasErrors()) {
            model.addAttribute("expenseId", id);
            model.addAttribute("categories", categoryService.getAvailableCategories(user));
            return "expense-edit";
        }

        try {
            expenseService.updateExpense(id, request, user);
            redirectAttributes.addFlashAttribute("success", "Expense updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/expenses";
    }

    // ============================================================
    // DELETE EXPENSE
    // ============================================================

    @PostMapping("/delete/{id}")
    public String deleteExpense(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        try {
            expenseService.deleteExpense(id, user);
            redirectAttributes.addFlashAttribute("success", "Expense deleted.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/expenses";
    }

    // ============================================================
    // CSV IMPORT
    // ============================================================

    @GetMapping("/import")
    public String importPage() {
        return "import"; // → templates/import.html
    }

    @PostMapping("/import")
    public String importCsv(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Please select a CSV file to upload.");
            return "redirect:/expenses/import";
        }

        try {
            List<String> results = expenseService.importFromCsv(file, user);
            redirectAttributes.addFlashAttribute("importResults", results);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Import failed: " + e.getMessage());
        }

        return "redirect:/expenses/import";
    }

    // ============================================================
    // CSV EXPORT
    // ============================================================

    @GetMapping("/export")
    public void exportCsv(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletResponse response) throws IOException {

        User user = authService.getUserByEmail(userDetails.getUsername());

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"smartspend-expenses.csv\"");

        byte[] csvBytes = expenseService.exportToCsv(user);
        response.getOutputStream().write(csvBytes);
    }

    // ============================================================
    // CUSTOM CATEGORY MANAGEMENT
    // ============================================================

    @PostMapping("/categories/add")
    public String addCategory(
            @RequestParam String name,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        try {
            categoryService.createCategory(name, user);
            redirectAttributes.addFlashAttribute("success", "Category '" + name + "' created!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/expenses";
    }

    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        try {
            categoryService.deleteCategory(id, user);
            redirectAttributes.addFlashAttribute("success", "Category deleted.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/expenses";
    }
}
