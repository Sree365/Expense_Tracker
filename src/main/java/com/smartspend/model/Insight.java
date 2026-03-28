package com.smartspend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Insight — stores the AI-generated financial analysis for a user.
 *
 * Each insight is tied to one user. The content field holds the full
 * text response from Gemini API. We keep all past insights so users
 * can review their history on the Insights page.
 */
@Entity
@Table(name = "insights")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Insight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // The full AI-generated text response — stored as TEXT (large string)
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // Whether this was auto-generated (month-end) or manually triggered
    private String triggerType; // "MANUAL" or "SCHEDULED"

    @Column(nullable = false)
    private LocalDateTime generatedAt;

    @PrePersist
    protected void onCreate() {
        this.generatedAt = LocalDateTime.now();
    }
}
