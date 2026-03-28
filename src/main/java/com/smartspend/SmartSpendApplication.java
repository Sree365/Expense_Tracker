package com.smartspend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SmartSpendApplication — the entry point of the entire Spring Boot app.
 *
 * @SpringBootApplication tells Spring to:
 *   - Scan all classes under com.smartspend for components
 *   - Auto-configure the database, security, web server, etc.
 *
 * @EnableScheduling activates the monthly insight scheduler.
 */
@SpringBootApplication
@EnableScheduling
public class SmartSpendApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartSpendApplication.class, args);
    }
}
