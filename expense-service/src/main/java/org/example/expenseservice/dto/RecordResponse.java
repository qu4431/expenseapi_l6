package org.example.expenseservice.dto;

import org.example.expenseservice.model.Record;
import java.math.BigDecimal;
import java.time.Instant;

public record RecordResponse(
        Long id,
        Long userId,
        Long categoryId,
        Long currencyId,
        String currencyCode,
        Instant createdAt,
        BigDecimal amount
) {
    public static RecordResponse from(Record r) {
        return new RecordResponse(
                r.getId(),
                r.getUserId(),
                r.getCategory().getId(),
                r.getCurrency().getId(),
                r.getCurrency().getCode(),
                r.getCreatedAt(),
                r.getAmount()
        );
    }
}
