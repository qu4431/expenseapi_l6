package org.example.expenseservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CurrencyRequest(
        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 10, message = "Currency code must be between 3 and 10 characters")
        String code,

        @NotNull(message = "Exchange rate is required")
        @DecimalMin(value = "0.0001", message = "Rate must be greater than 0")
        BigDecimal rate
) {}
