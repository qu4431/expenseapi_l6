package org.example.userservice.service;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import org.springframework.stereotype.Component;

@Component
public class UserMetrics {

    private final LongCounter usersRegisteredCounter;

    public UserMetrics(OpenTelemetry openTelemetry) {
        Meter meter = openTelemetry.getMeter("user-service");
        this.usersRegisteredCounter = meter.counterBuilder("users.registered")
                .setDescription("Total number of registered users")
                .build();
    }

    public void incrementUsersRegistered() {
        usersRegisteredCounter.add(1);
    }
}