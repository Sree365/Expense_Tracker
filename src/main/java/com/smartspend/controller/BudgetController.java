package com.smartspend.controller;

import com.smartspend.dto.BudgetDto.*;
import com.smartspend.model.User;
import com.smartspend.service.AuthService;
import com.smartspend.service.BudgetService;
import com.smartspend.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.YearMonth;
import java.util.List;

@Controller
@RequestMapping("/budget")
public class BudgetController {

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private AuthService authService;

    @GetMapping
    public String budgetPage(
            @RequestParam(required = false) String month,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());
        String currentMonth = (month != null) ? month : YearMonth.now().toString();

        List<BudgetResponse> budgets = budgetService.getBudgetsWithProgress(user, currentMonth);
        List<?> categories = categoryService.getAvailableCategories(user);

        model.addAttribute("budgets", budgets);
        model.addAttribute("categories", categories);
        model.addAttribute("budgetRequest", new BudgetRequest());
        model.addAttribute("currentMonth", currentMonth);

        return "budget";
    }

    @PostMapping("/set")
    public String setBudget(
            @Valid @ModelAttribute("budgetRequest") BudgetRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Please fill in all required fields.");
            return "redirect:/budget";
        }

        User user = authService.getUserByEmail(userDetails.getUsername());

        try {
            budgetService.setBudget(request, user);
            redirectAttributes.addFlashAttribute("success", "Budget saved successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/budget?month=" + request.getMonth();
    }

    @PostMapping("/delete/{id}")
    public String deleteBudget(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        try {
            budgetService.deleteBudget(id, user);
            redirectAttributes.addFlashAttribute("success", "Budget removed.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/budget";
    }
}
