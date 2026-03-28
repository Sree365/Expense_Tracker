package com.smartspend;

import com.smartspend.model.Category;
import com.smartspend.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * DataInitializer — runs automatically when the app starts.
 *
 * It seeds the predefined expense categories into the database
 * only if they don't already exist. This is safe to run on every startup.
 *
 * CommandLineRunner is a Spring interface — any class that implements it
 * will have its run() method called right after the app starts up.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private CategoryRepository categoryRepository;

    private static final List<String> PREDEFINED_CATEGORIES = List.of(
            "Food",
            "Transport",
            "Rent",
            "Entertainment",
            "Health",
            "Shopping",
            "Utilities",
            "Other"
    );

    @Override
    public void run(String... args) {
        List<Category> existingPredefined = categoryRepository.findByUserIsNull();

        for (String name : PREDEFINED_CATEGORIES) {
            boolean alreadyExists = existingPredefined.stream()
                    .anyMatch(c -> c.getName().equalsIgnoreCase(name));

            if (!alreadyExists) {
                Category category = Category.builder()
                        .name(name)
                        .user(null) // null = predefined, visible to all users
                        .build();
                categoryRepository.save(category);
            }
        }

        System.out.println("✅ SmartSpend: Predefined categories initialized.");
    }
}
