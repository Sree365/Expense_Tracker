package com.smartspend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import jakarta.mail.internet.MimeMessage;

/**
 * EmailService — sends emails via Gmail SMTP.
 *
 * Used for two purposes:
 * 1. Email verification when a new user registers
 * 2. OTP (one-time password) for OTP-based login
 *
 * All credentials are in application.properties — never hardcode them here.
 */
@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.base-url}")
    private String baseUrl;

    /**
     * Sends the email verification code to a newly registered user.
     * The user must enter this 6-digit code to activate their account.
     */
    public void sendVerificationEmail(String toEmail, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("SmartSpend — Verify Your Email");

            String htmlContent = """
                <div style="font-family: Arial, sans-serif; max-width: 500px; margin: auto;">
                    <h2 style="color: #2563eb;">Welcome to SmartSpend 💰</h2>
                    <p>Thank you for registering! Please use the code below to verify your email address.</p>
                    <div style="background: #f3f4f6; padding: 20px; text-align: center;
                                border-radius: 8px; margin: 20px 0;">
                        <h1 style="color: #2563eb; letter-spacing: 8px; font-size: 36px;">%s</h1>
                    </div>
                    <p style="color: #6b7280;">This code expires in <strong>30 minutes</strong>.</p>
                    <p style="color: #6b7280;">If you did not create a SmartSpend account, ignore this email.</p>
                </div>
                """.formatted(code);

            helper.setText(htmlContent, true);
            mailSender.send(message);

        } catch (Exception e) {
            throw new RuntimeException("Failed to send verification email: " + e.getMessage());
        }
    }

    /**
     * Sends a 6-digit OTP to a user who wants to log in via OTP instead of password.
     * The OTP expires in 10 minutes.
     */
    public void sendOtpEmail(String toEmail, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("SmartSpend — Your Login OTP");

            String htmlContent = """
                <div style="font-family: Arial, sans-serif; max-width: 500px; margin: auto;">
                    <h2 style="color: #2563eb;">SmartSpend Login OTP</h2>
                    <p>Your one-time login code is:</p>
                    <div style="background: #f3f4f6; padding: 20px; text-align: center;
                                border-radius: 8px; margin: 20px 0;">
                        <h1 style="color: #2563eb; letter-spacing: 8px; font-size: 36px;">%s</h1>
                    </div>
                    <p style="color: #dc2626;"><strong>This OTP expires in 10 minutes.</strong></p>
                    <p style="color: #6b7280;">If you did not request this OTP, please ignore this email.</p>
                </div>
                """.formatted(otp);

            helper.setText(htmlContent, true);
            mailSender.send(message);

        } catch (Exception e) {
            throw new RuntimeException("Failed to send OTP email: " + e.getMessage());
        }
    }
}
