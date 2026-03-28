package com.smartspend.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Category — represents an expense category.
 *
 * If user is NULL, it's a predefined system category (Food, Transport, etc.)
 * If user is set, it's a custom category created by that specific user.
 */
@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    // null = predefined/system category; set = user-created custom category
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
}
