package com.smartspend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO (Data Transfer Object) classes — these are simple containers
 * used to receive form data from the frontend. They are NOT entities.
 *
 * We use DTOs instead of passing User directly to avoid exposing
 * internal fields like hashed passwords or roles to the frontend.
 */
public class AuthDto {

    // ---- Registration Request ----
    @Data
    public static class RegisterRequest {
        @Email(message = "Please enter a valid email address")
        @NotBlank(message = "Email is required")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        private String password;
    }

    // ---- Email+Password Login Request ----
    @Data
    public static class LoginRequest {
        @Email
        @NotBlank
        private String email;

        @NotBlank
        private String password;
    }

    // ---- OTP Login — Step 1: request OTP ----
    @Data
    public static class OtpRequest {
        @Email
        @NotBlank
        private String email;
    }

    // ---- OTP Login — Step 2: submit the code ----
    @Data
    public static class OtpVerifyRequest {
        @Email
        @NotBlank
        private String email;

        @NotBlank
        private String otp;
    }

    // ---- Email Verification ----
    @Data
    public static class VerifyEmailRequest {
        @Email
        @NotBlank
        private String email;

        @NotBlank
        private String code;
    }

    // ---- JWT Response (returned after successful login) ----
    @Data
    public static class AuthResponse {
        private String token;
        private String email;
        private String role;

        public AuthResponse(String token, String email, String role) {
            this.token = token;
            this.email = email;
            this.role = role;
        }
    }
}
