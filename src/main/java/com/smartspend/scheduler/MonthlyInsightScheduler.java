package com.smartspend.scheduler;

import com.smartspend.model.User;
import com.smartspend.repository.UserRepository;
import com.smartspend.service.AIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;

/**
 * MonthlyInsightScheduler — automatically generates AI insights for all users
 * at the end of each month.
 *
 * @Scheduled(cron = "0 0 23 28-31 * ?") means:
 *   - At 23:00 (11 PM)
 *   - On days 28-31 of any month
 *   - Every month
 *
 * Spring's @Scheduled checks each day at 11 PM if it's the last day of the month.
 * If today is the last day, it runs the job. Otherwise, it skips.
 *
 * This requires @EnableScheduling on SmartSpendApplication (already added).
 */
@Component
public class MonthlyInsightScheduler {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AIService aiService;

    /**
     * Runs at 11 PM on days 28-31 of every month.
     * Only actually generates insights on the LAST day of the month.
     */
    @Scheduled(cron = "0 0 23 28-31 * ?")
    public void generateMonthlyInsightsForAllUsers() {
        // Check if today is really the last day of the current month
        YearMonth currentMonth = YearMonth.now();
        int today = java.time.LocalDate.now().getDayOfMonth();
        int lastDay = currentMonth.lengthOfMonth();

        if (today != lastDay) {
            return; // Not the last day — skip
        }

        System.out.println("🤖 SmartSpend Scheduler: Generating monthly insights for all users...");

        List<User> allUsers = userRepository.findAll();
        int successCount = 0;
        int failCount = 0;

        for (User user : allUsers) {
            if (!user.isVerified()) continue; // Skip unverified users

            try {
                aiService.generateInsightForMonth(user, currentMonth, "SCHEDULED");
                successCount++;
                System.out.println("  ✅ Insight generated for: " + user.getEmail());
            } catch (Exception e) {
                failCount++;
                System.out.println("  ❌ Failed for " + user.getEmail() + ": " + e.getMessage());
            }
        }

        System.out.println("🤖 Scheduler done. Success: " + successCount + ", Failed: " + failCount);
    }
}
