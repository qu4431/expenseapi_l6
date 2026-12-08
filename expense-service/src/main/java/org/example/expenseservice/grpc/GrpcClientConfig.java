package org.example.expenseservice.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.example.grpc.auth.AuthServiceGrpc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GrpcClientConfig {

    @Bean(destroyMethod = "shutdown")
    public ManagedChannel userServiceChannel(
            @Value("${user.service.grpc.host:localhost}") String host,
            @Value("${user.service.grpc.port:50051}") int port
    ) {
        return ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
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
