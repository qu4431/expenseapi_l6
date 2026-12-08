package org.example.expenseservice.dto;

import org.example.expenseservice.model.Currency;
import java.math.BigDecimal;

public record CurrencyResponse(Long id, String code, BigDecimal rate) {
    public static CurrencyResponse from(Currency c) {
        return new CurrencyResponse(c.getId(), c.getCode(), c.getRate());
    }
}
