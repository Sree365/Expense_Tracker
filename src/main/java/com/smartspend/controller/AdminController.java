package com.smartspend.controller;

import com.smartspend.model.User;
import com.smartspend.service.AdminService;
import com.smartspend.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * AdminController — only accessible to users with ADMIN role.
 * The @PreAuthorize annotation checks the role before the method runs.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @GetMapping
    public String adminPage(Model model) {
        model.addAttribute("users", adminService.getAllUsers());
        model.addAttribute("totalUsers", adminService.getTotalUsers());
        model.addAttribute("totalExpenses", adminService.getTotalExpenses());
        model.addAttribute("allExpenses", adminService.getAllExpenses());
        return "admin";
    }

    @PostMapping("/users/delete/{id}")
    public String deleteUser(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            adminService.deleteUser(id);
            redirectAttributes.addFlashAttribute("success", "User deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin";
    }
}
