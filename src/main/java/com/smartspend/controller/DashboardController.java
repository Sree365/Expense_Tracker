package com.smartspend.controller;

import com.smartspend.model.Expense;
import com.smartspend.model.Insight;
import com.smartspend.model.User;
import com.smartspend.service.AIService;
import com.smartspend.service.AuthService;
import com.smartspend.service.ExpenseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * DashboardController — the main landing page after login.
 *
 * Loads:
 * - Last 15 recent transactions
 * - Monthly totals for the last 6 months (for the bar chart)
 * - Latest AI insight card
 */
@Controller
public class DashboardController {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private AIService aiService;

    @Autowired
    private AuthService authService;

    @GetMapping("/dashboard")
    public String dashboard(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        List<Expense> recentExpenses = expenseService.getRecentExpenses(user);
        List<Object[]> monthlyTotals = expenseService.getMonthlyTotals(user);
        Insight latestInsight = aiService.getLatestInsight(user);

        model.addAttribute("user", user);
        model.addAttribute("recentExpenses", recentExpenses);
        model.addAttribute("monthlyTotals", monthlyTotals);
        model.addAttribute("latestInsight", latestInsight);

        return "dashboard";
    }
}
