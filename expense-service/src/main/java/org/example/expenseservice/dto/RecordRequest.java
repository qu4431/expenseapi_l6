package org.example.expenseservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public record RecordRequest(
        Long userId,

        @NotNull(message = "category_id is required")
        Long categoryId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be at least 0.01")
        BigDecimal amount,

        @Size(min = 3, max = 10, message = "currency_code must be between 3 and 10 characters")
        String currencyCode,

        Instant createdAt
) {}
