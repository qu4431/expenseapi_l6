package org.example.expenseservice.service;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.DoubleCounter;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RecordMetrics {

    private static final Logger log = LoggerFactory.getLogger(RecordMetrics.class);

    private final LongCounter expensesCreatedCounter;
    private final DoubleCounter expenseAmountCounter;
    private final DoubleHistogram expenseCreationDuration;

    public RecordMetrics(OpenTelemetry openTelemetry) {
        Meter meter = openTelemetry.getMeter("expense-service");

        this.expensesCreatedCounter = meter.counterBuilder("expenses.created")
                .setDescription("Total number of created expense records")
                .build();

        this.expenseAmountCounter = meter.counterBuilder("expense.amount")
                .ofDoubles()
                .setDescription("Total amount of expenses by currency")
                .build();

        this.expenseCreationDuration = meter.histogramBuilder("expense.creation.duration")
                .setDescription("Duration of expense creation including gRPC user validation")
                .setUnit("ms")
                .build();
    }

    public void recordExpenseCreated(String currencyCode, double amount, long durationMs) {
        Attributes attrs = Attributes.of(AttributeKey.stringKey("currency"), currencyCode);
        expensesCreatedCounter.add(1, attrs);
        expenseAmountCounter.add(amount, attrs);
        expenseCreationDuration.record(durationMs, attrs);
        log.info("Recorded expense metrics: currency={}, amount={}, durationMs={}", currencyCode, amount, durationMs);
    }
}