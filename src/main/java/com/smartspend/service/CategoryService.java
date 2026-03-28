package com.smartspend.service;

import com.smartspend.model.Category;
import com.smartspend.model.User;
import com.smartspend.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CategoryService — manages both predefined and custom categories.
 *
 * Predefined categories (Food, Transport, etc.) are seeded on startup by DataInitializer.
 * Users can also create their own custom categories.
 */
@Service
@Transactional
public class CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;

    /** Returns predefined categories + user's own custom categories */
    public List<Category> getAvailableCategories(User user) {
        return categoryRepository.findAllAvailableForUser(user);
    }

    /** Returns only the user's custom categories (for the manage page) */
    public List<Category> getUserCategories(User user) {
        return categoryRepository.findByUser(user);
    }

    /** Creates a new custom category for the user */
    public Category createCategory(String name, User user) {
        if (categoryRepository.existsByNameAndUser(name, user)) {
            throw new RuntimeException("You already have a category named '" + name + "'.");
        }

        Category category = Category.builder()
                .name(name.trim())
                .user(user)
                .build();

        return categoryRepository.save(category);
    }

    /** Deletes a user's custom category — only if it belongs to them */
    public void deleteCategory(Long categoryId, User user) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new RuntimeException("Category not found."));

        if (category.getUser() == null || !category.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("You cannot delete a predefined or another user's category.");
        }

        categoryRepository.delete(category);
    }
}
