package com.smartspend.repository;

import com.smartspend.model.Category;
import com.smartspend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Get all predefined categories (user is null)
    List<Category> findByUserIsNull();

    // Get all custom categories for a specific user
    List<Category> findByUser(User user);

    // Get both predefined + user's custom categories (used in expense form dropdowns)
    @Query("SELECT c FROM Category c WHERE c.user IS NULL OR c.user = :user")
    List<Category> findAllAvailableForUser(@Param("user") User user);

    // Check if a custom category name already exists for a user
    boolean existsByNameAndUser(String name, User user);
}
