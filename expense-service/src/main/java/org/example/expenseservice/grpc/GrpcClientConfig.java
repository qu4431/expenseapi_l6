package org.example.expenseservice.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.example.grpc.auth.AuthServiceGrpc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.grpc.v1_6.GrpcTelemetry;

@Configuration
public class GrpcClientConfig {

    @Bean(destroyMethod = "shutdown")
    public ManagedChannel userServiceChannel(
            OpenTelemetry openTelemetry,
            @Value("${user.service.grpc.host:localhost}") String host,
            @Value("${user.service.grpc.port:50051}") int port) {
        return ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .intercept(GrpcTelemetry.create(openTelemetry).newClientInterceptor())
                .build();
    }

    @Bean
    public AuthServiceGrpc.AuthServiceBlockingStub authServiceStub(
            ManagedChannel userServiceChannel,
            JwtClientInterceptor jwtClientInterceptor
    ) {
        return AuthServiceGrpc.newBlockingStub(userServiceChannel)
                .withInterceptors(jwtClientInterceptor);
    }
}
