package com.smartspend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ExpenseDto {

    @Data
    public static class ExpenseRequest {

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        private BigDecimal amount;

        @NotNull(message = "Category is required")
        private Long categoryId;

        private String description;

        @NotNull(message = "Date is required")
        private LocalDate date;
    }

    @Data
    public static class ExpenseResponse {
        private Long id;
        private BigDecimal amount;
        private String categoryName;
        private Long categoryId;
        private String description;
        private LocalDate date;
    }
}
