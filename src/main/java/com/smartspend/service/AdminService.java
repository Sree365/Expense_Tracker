package com.smartspend.service;

import com.smartspend.model.User;
import com.smartspend.repository.ExpenseRepository;
import com.smartspend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AdminService — handles admin-only operations.
 * All methods here must only be called from AdminController,
 * which is already protected with .hasRole("ADMIN") in SecurityConfig.
 */
@Service
@Transactional
public class AdminService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    /** Returns all users in the system */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Deletes any user account by ID (admin power).
     * Cascading deletes must be configured via DB or manual cleanup.
     */
    public void deleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found."));
        userRepository.delete(user);
    }

    /** Returns all expenses across all users (for admin reports) */
    public List<?> getAllExpenses() {
        return expenseRepository.findAllByOrderByDateDesc();
    }

    /** Total number of registered users */
    public long getTotalUsers() {
        return userRepository.count();
    }

    /** Total number of expenses across the whole platform */
    public long getTotalExpenses() {
        return expenseRepository.count();
    }
}
