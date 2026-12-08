package org.example.userservice.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.grpc.v1_6.GrpcTelemetry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class GrpcServerRunner {

    private final int grpcPort;
    private final UserGrpcService userGrpcService;
    private final AuthServerInterceptor authServerInterceptor;
    private final OpenTelemetry openTelemetry;
    private Server server;

    public GrpcServerRunner(
            @Value("${grpc.port:50051}") int grpcPort,
            UserGrpcService userGrpcService,
            AuthServerInterceptor authServerInterceptor,
            OpenTelemetry openTelemetry
    ) {
        this.grpcPort = grpcPort;
        this.userGrpcService = userGrpcService;
        this.authServerInterceptor = authServerInterceptor;
        this.openTelemetry = openTelemetry;
    }

    @PostConstruct
    public void start() throws IOException {
        this.server = ServerBuilder.forPort(grpcPort)
                .addService(userGrpcService)
                .intercept(GrpcTelemetry.create(openTelemetry).newServerInterceptor())
                .intercept(authServerInterceptor)
                .build()
                .start();
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.shutdown();
        }
    }
}