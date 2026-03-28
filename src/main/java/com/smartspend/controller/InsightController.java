package com.smartspend.controller;

import com.smartspend.model.Insight;
import com.smartspend.model.User;
import com.smartspend.service.AIService;
import com.smartspend.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/insights")
public class InsightController {

    @Autowired
    private AIService aiService;

    @Autowired
    private AuthService authService;

    @GetMapping
    public String insightsPage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());
        List<Insight> insights = aiService.getUserInsights(user);

        model.addAttribute("insights", insights);
        return "insights";
    }

    /**
     * Triggers AI insight generation on-demand.
     * This calls Gemini API — may take 2-5 seconds.
     */
    @PostMapping("/generate")
    public String generateInsight(
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        User user = authService.getUserByEmail(userDetails.getUsername());

        try {
            aiService.generateInsight(user);
            redirectAttributes.addFlashAttribute("success",
                "✅ AI insight generated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                "Failed to generate insight: " + e.getMessage());
        }

        return "redirect:/insights";
    }
}
