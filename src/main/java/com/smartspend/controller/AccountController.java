package com.smartspend.controller;

import com.smartspend.model.User;
import com.smartspend.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
public class AccountController {

    @Autowired
    private AuthService authService;

    @GetMapping
    public String accountPage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = authService.getUserByEmail(userDetails.getUsername());
        model.addAttribute("user", user);
        return "account";
    }

    @PostMapping("/delete")
    public String deleteAccount(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {

        try {
            authService.deleteAccount(userDetails.getUsername());

            // Clear the JWT cookie
            Cookie cookie = new Cookie("jwt", "");
            cookie.setMaxAge(0);
            cookie.setPath("/");
            response.addCookie(cookie);

            return "redirect:/login?logout=true";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/account";
        }
    }
}
