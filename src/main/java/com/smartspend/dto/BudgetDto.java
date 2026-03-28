package com.smartspend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

public class BudgetDto {

    @Data
    public static class BudgetRequest {

        // null = overall monthly budget; set = per-category budget
        private Long categoryId;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Budget must be at least ₹1")
        private BigDecimal amount;

        @NotBlank(message = "Month is required")
        private String month; // Format: "YYYY-MM"
    }

    @Data
    public static class BudgetResponse {
        private Long id;
        private Long categoryId;
        private String categoryName;
        private BigDecimal amount;
        private BigDecimal spent;
        private String month;
        private double percentage; // spent / amount * 100
    }
}
