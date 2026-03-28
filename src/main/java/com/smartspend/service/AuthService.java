package com.smartspend.service;

import com.smartspend.dto.AuthDto.*;
import com.smartspend.model.User;
import com.smartspend.repository.UserRepository;
import com.smartspend.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * AuthService — handles all authentication logic.
 *
 * This service is called by AuthController and handles:
 * - Register: create user, send verification email
 * - Verify Email: validate the 6-digit code
 * - Login (password): validate credentials, return JWT
 * - Login (OTP): send OTP email, then verify OTP
 */
@Service
@Transactional
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuthenticationManager authenticationManager;

    private final SecureRandom random = new SecureRandom();

    // ============================================================
    // REGISTRATION
    // ============================================================

    /**
     * Registers a new user.
     * - Checks email is not already taken
     * - Hashes the password with BCrypt
     * - Generates a 6-digit verification code
     * - Sends the verification email
     */
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("An account with this email already exists.");
        }

        String verificationCode = generateSixDigitCode();

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword())) // NEVER store plain text
                .role(User.Role.USER)
                .isVerified(false)
                .verificationCode(verificationCode)
                .build();

        userRepository.save(user);
        emailService.sendVerificationEmail(request.getEmail(), verificationCode);
    }

    // ============================================================
    // EMAIL VERIFICATION
    // ============================================================

    /**
     * Verifies the user's email using the 6-digit code they received.
     * Once verified, the user can log in.
     */
    public void verifyEmail(VerifyEmailRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Account not found."));

        if (user.isVerified()) {
            throw new RuntimeException("This account is already verified.");
        }

        if (!request.getCode().equals(user.getVerificationCode())) {
            throw new RuntimeException("Invalid verification code. Please check your email.");
        }

        user.setVerified(true);
        user.setVerificationCode(null); // Clear the code after use
        userRepository.save(user);
    }

    // ============================================================
    // PASSWORD LOGIN
    // ============================================================

    /**
     * Authenticates using email + password.
     * Returns a JWT token if successful.
     */
    public AuthResponse loginWithPassword(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password."));

        if (!user.isVerified()) {
            throw new RuntimeException("Please verify your email before logging in.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(), request.getPassword())
            );
        } catch (AuthenticationException e) {
            throw new RuntimeException("Invalid email or password.");
        }

        String token = jwtUtil.generateToken(user.getEmail());
        return new AuthResponse(token, user.getEmail(), user.getRole().name());
    }

    // ============================================================
    // OTP LOGIN — STEP 1: Send OTP
    // ============================================================

    /**
     * Generates a 6-digit OTP and emails it to the user.
     * OTP expires in 10 minutes.
     */
    public void sendOtp(OtpRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("No account found with this email."));

        if (!user.isVerified()) {
            throw new RuntimeException("Please verify your email first.");
        }

        String otp = generateSixDigitCode();
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(10));
        userRepository.save(user);

        emailService.sendOtpEmail(user.getEmail(), otp);
    }

    // ============================================================
    // OTP LOGIN — STEP 2: Verify OTP
    // ============================================================

    /**
     * Verifies the OTP and returns a JWT token if valid.
     */
    public AuthResponse verifyOtp(OtpVerifyRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Account not found."));

        if (user.getOtpCode() == null || user.getOtpExpiry() == null) {
            throw new RuntimeException("No OTP was requested. Please request a new OTP.");
        }

        if (LocalDateTime.now().isAfter(user.getOtpExpiry())) {
            user.setOtpCode(null);
            user.setOtpExpiry(null);
            userRepository.save(user);
            throw new RuntimeException("OTP has expired. Please request a new one.");
        }

        if (!request.getOtp().equals(user.getOtpCode())) {
            throw new RuntimeException("Invalid OTP. Please try again.");
        }

        // Clear OTP after successful use
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getEmail());
        return new AuthResponse(token, user.getEmail(), user.getRole().name());
    }

    // ============================================================
    // HELPERS
    // ============================================================

    /** Generates a random 6-digit code (100000 to 999999) */
    private String generateSixDigitCode() {
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }

    /** Loads a user entity by email — used by other services */
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
    }

    /** Deletes a user and all their data */
    public void deleteAccount(String email) {
        User user = getUserByEmail(email);
        userRepository.delete(user);
    }
}
