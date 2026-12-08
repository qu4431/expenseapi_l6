package org.example.userservice.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerInterceptors;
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
    private Server server;

    public GrpcServerRunner(
            @Value("${grpc.port:50051}") int grpcPort,
            UserGrpcService userGrpcService,
            AuthServerInterceptor authServerInterceptor
    ) {
        this.grpcPort = grpcPort;
        this.userGrpcService = userGrpcService;
        this.authServerInterceptor = authServerInterceptor;
    }

    @PostConstruct
    public void start() throws IOException {
        server = ServerBuilder.forPort(grpcPort)
                .addService(ServerInterceptors.intercept(userGrpcService, authServerInterceptor))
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
