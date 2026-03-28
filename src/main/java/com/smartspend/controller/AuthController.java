package com.smartspend.controller;

import com.smartspend.dto.AuthDto.*;
import com.smartspend.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController — handles registration, login, OTP, and email verification.
 *
 * This is a @Controller (not @RestController) because it returns HTML page names
 * (Thymeleaf templates), not JSON responses.
 *
 * After a successful login, the JWT token is stored in an HttpOnly cookie named "jwt".
 * HttpOnly means JavaScript cannot read it — preventing XSS attacks.
 */
@Controller
public class AuthController {

    @Autowired
    private AuthService authService;

    // ============================================================
    // HOME
    // ============================================================

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    // ============================================================
    // REGISTER
    // ============================================================

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        return "register"; // → templates/register.html
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerRequest") RegisterRequest request,
            BindingResult bindingResult,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            authService.register(request);
            // Redirect to verify-email page and tell it which email to show
            return "redirect:/verify-email?email=" + request.getEmail() + "&registered=true";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
    }

    // ============================================================
    // VERIFY EMAIL
    // ============================================================

    @GetMapping("/verify-email")
    public String verifyEmailPage(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Boolean registered,
            Model model) {

        model.addAttribute("verifyRequest", new VerifyEmailRequest());
        if (email != null) model.addAttribute("email", email);
        if (Boolean.TRUE.equals(registered)) {
            model.addAttribute("success",
                "Registration successful! Check your email for the verification code.");
        }
        return "verify-email";
    }

    @PostMapping("/verify-email")
    public String verifyEmail(
            @Valid @ModelAttribute("verifyRequest") VerifyEmailRequest request,
            BindingResult bindingResult,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "verify-email";
        }

        try {
            authService.verifyEmail(request);
            return "redirect:/login?verified=true";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("email", request.getEmail());
            return "verify-email";
        }
    }

    // ============================================================
    // LOGIN
    // ============================================================

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) Boolean verified,
            @RequestParam(required = false) Boolean logout,
            Model model) {

        model.addAttribute("loginRequest", new LoginRequest());
        model.addAttribute("otpRequest", new OtpRequest());

        if (Boolean.TRUE.equals(verified)) {
            model.addAttribute("success", "Email verified! You can now log in.");
        }
        if (Boolean.TRUE.equals(logout)) {
            model.addAttribute("success", "You have been logged out successfully.");
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @Valid @ModelAttribute("loginRequest") LoginRequest request,
            BindingResult bindingResult,
            Model model,
            HttpServletResponse response) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("otpRequest", new OtpRequest());
            return "login";
        }

        try {
            AuthResponse authResponse = authService.loginWithPassword(request);
            setJwtCookie(response, authResponse.getToken());
            return "redirect:/dashboard";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("otpRequest", new OtpRequest());
            return "login";
        }
    }

    // ============================================================
    // OTP LOGIN — Step 1: Request OTP
    // ============================================================

    @PostMapping("/auth/request-otp")
    public String requestOtp(
            @Valid @ModelAttribute("otpRequest") OtpRequest request,
            BindingResult bindingResult,
            Model model) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("loginRequest", new LoginRequest());
            return "login";
        }

        try {
            authService.sendOtp(request);
            return "redirect:/auth/verify-otp?email=" + request.getEmail();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("loginRequest", new LoginRequest());
            model.addAttribute("otpRequest", request);
            return "login";
        }
    }

    // ============================================================
    // OTP LOGIN — Step 2: Verify OTP
    // ============================================================

    @GetMapping("/auth/verify-otp")
    public String verifyOtpPage(@RequestParam String email, Model model) {
        model.addAttribute("otpVerifyRequest", new OtpVerifyRequest());
        model.addAttribute("email", email);
        return "verify-otp";
    }

    @PostMapping("/auth/verify-otp")
    public String verifyOtp(
            @Valid @ModelAttribute("otpVerifyRequest") OtpVerifyRequest request,
            BindingResult bindingResult,
            Model model,
            HttpServletResponse response) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("email", request.getEmail());
            return "verify-otp";
        }

        try {
            AuthResponse authResponse = authService.verifyOtp(request);
            setJwtCookie(response, authResponse.getToken());
            return "redirect:/dashboard";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("email", request.getEmail());
            return "verify-otp";
        }
    }

    // ============================================================
    // LOGOUT
    // ============================================================

    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        // Clear the JWT cookie
        Cookie cookie = new Cookie("jwt", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);
        return "redirect:/login?logout=true";
    }

    // ============================================================
    // HELPER
    // ============================================================

    /**
     * Sets the JWT as an HttpOnly cookie so JS cannot read it.
     * Path "/" means it's sent with every request to this server.
     */
    private void setJwtCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("jwt", token);
        cookie.setHttpOnly(true); // Prevents JavaScript access (XSS protection)
        cookie.setPath("/");
        cookie.setMaxAge(86400); // 24 hours
        response.addCookie(cookie);
    }
}
