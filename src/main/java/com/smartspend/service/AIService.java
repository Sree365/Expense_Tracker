package com.smartspend.service;

import com.smartspend.model.Expense;
import com.smartspend.model.Insight;
import com.smartspend.model.User;
import com.smartspend.repository.ExpenseRepository;
import com.smartspend.repository.InsightRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AIService — the ONLY class that communicates with the Gemini API.
 *
 * This service:
 * 1. Collects the user's expense data for the current (or specified) month
 * 2. Builds a structured text prompt summarizing the data
 * 3. Sends the prompt to Gemini and gets back financial insights
 * 4. Saves the AI response as an Insight entity in the database
 *
 * All Gemini API calls go through here — never call Gemini from a controller.
 */
@Service
@Transactional
public class AIService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private InsightRepository insightRepository;

    private final RestTemplate restTemplate = new RestTemplate();

    // ============================================================
    // MAIN ENTRY POINT: Generate insight for current month
    // ============================================================

    /**
     * Generates an AI insight for the current month's expenses.
     * Called when user clicks "Get Insights" on the Insights page.
     */
    public Insight generateInsight(User user) {
        return generateInsightForMonth(user, YearMonth.now(), "MANUAL");
    }

    /**
     * Generates an AI insight for a specific month.
     * Called by the monthly scheduler at end of month.
     */
    public Insight generateInsightForMonth(User user, YearMonth yearMonth, String triggerType) {
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        // Step 1: Gather expense data
        List<Expense> expenses = expenseRepository
                .findByUserAndDateBetweenOrderByDateDesc(user, start, end);

        if (expenses.isEmpty()) {
            Insight noDataInsight = Insight.builder()
                    .user(user)
                    .content("No expenses found for " + yearMonth.format(
                            DateTimeFormatter.ofPattern("MMMM yyyy")) +
                            ". Start adding your expenses to get AI-powered insights!")
                    .triggerType(triggerType)
                    .build();
            return insightRepository.save(noDataInsight);
        }

        // Step 2: Build the prompt
        String prompt = buildPrompt(user, expenses, yearMonth);

        // Step 3: Call Gemini API
        String aiResponse = callGeminiApi(prompt);

        // Step 4: Save and return the insight
        Insight insight = Insight.builder()
                .user(user)
                .content(aiResponse)
                .triggerType(triggerType)
                .build();

        return insightRepository.save(insight);
    }

    // ============================================================
    // PROMPT BUILDER
    // ============================================================

    /**
     * Builds a structured text prompt from the user's expense data.
     * The more structured and detailed the prompt, the better Gemini's response.
     */
    private String buildPrompt(User user, List<Expense> expenses, YearMonth yearMonth) {
        String monthName = yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"));

        // Calculate total spend
        BigDecimal totalSpent = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Group expenses by category and sum them
        Map<String, BigDecimal> byCategory = new HashMap<>();
        for (Expense e : expenses) {
            String catName = e.getCategory().getName();
            byCategory.merge(catName, e.getAmount(), BigDecimal::add);
        }

        // Build the category breakdown text
        StringBuilder categoryBreakdown = new StringBuilder();
        byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(entry -> {
                    double pct = entry.getValue()
                            .divide(totalSpent, 4, java.math.RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .doubleValue();
                    categoryBreakdown.append(String.format("  - %s: ₹%.2f (%.1f%%)\n",
                            entry.getKey(), entry.getValue(), pct));
                });

        // Build list of individual expenses (max 20 for prompt length)
        String expenseList = expenses.stream()
                .limit(20)
                .map(e -> String.format("  - %s | %s | ₹%.2f | %s",
                        e.getDate(), e.getCategory().getName(),
                        e.getAmount(), e.getDescription() != null ? e.getDescription() : ""))
                .collect(Collectors.joining("\n"));

        return String.format("""
            You are SmartSpend, a personal finance advisor. Analyze the following expense data \
            for the user and provide clear, actionable financial insights in plain English. \
            Be specific, friendly, and encouraging. Use ₹ for currency. Keep your response \
            to 4-6 bullet points maximum.
            
            Month: %s
            Total Spent: ₹%.2f
            Number of Transactions: %d
            
            Spending by Category:
            %s
            
            Recent Transactions (up to 20):
            %s
            
            Please provide:
            1. A brief summary of overall spending
            2. Category-wise observations (what's high, what's reasonable)
            3. Any spending patterns or anomalies you notice
            4. 2-3 specific, practical tips to save money next month
            5. An encouraging closing remark
            
            Format your response with clear sections and bullet points. Use Indian financial context.
            """,
                monthName,
                totalSpent,
                expenses.size(),
                categoryBreakdown,
                expenseList
        );
    }

    // ============================================================
    // GEMINI API CALL
    // ============================================================

    /**
     * Sends the prompt to Gemini and returns the text response.
     * Uses RestTemplate to make an HTTP POST request to the Gemini REST API.
     */
    @SuppressWarnings("unchecked")
    private String callGeminiApi(String prompt) {
        String url = geminiApiUrl + "?key=" + geminiApiKey;

        // Build the request body in the format Gemini expects
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.7,
                        "maxOutputTokens", 1024
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                // Navigate the nested JSON: candidates[0].content.parts[0].text
                List<Map<String, Object>> candidates =
                        (List<Map<String, Object>>) response.getBody().get("candidates");

                if (candidates != null && !candidates.isEmpty()) {
                    Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
                    List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                    return (String) parts.get(0).get("text");
                }
            }

            return "⚠️ AI insight could not be generated at this time. Please try again later.";

        } catch (Exception e) {
            return "⚠️ Unable to connect to AI service. Error: " + e.getMessage() +
                   "\n\nPlease check your Gemini API key in application.properties and try again.";
        }
    }

    // ============================================================
    // FETCH INSIGHTS
    // ============================================================

    public List<Insight> getUserInsights(User user) {
        return insightRepository.findByUserOrderByGeneratedAtDesc(user);
    }

    public Insight getLatestInsight(User user) {
        return insightRepository.findTopByUserOrderByGeneratedAtDesc(user).orElse(null);
    }
}
