package org.example.userservice.grpc;

import io.grpc.stub.StreamObserver;
import org.example.grpc.auth.*;
import org.example.userservice.model.User;
import org.example.userservice.repository.UserRepository;
import org.example.userservice.security.JwtService;
import org.springframework.stereotype.Service;

@Service
public class UserGrpcService extends AuthServiceGrpc.AuthServiceImplBase {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    public UserGrpcService(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    @Override
    public void validateToken(ValidateTokenRequest request, StreamObserver<ValidateTokenResponse> responseObserver) {
        try {
            JwtService.TokenClaims claims = jwtService.parseToken(request.getToken());
            User user = userRepository.findById(claims.userId()).orElse(null);
            if (user == null) {
                responseObserver.onNext(ValidateTokenResponse.newBuilder().setIsValid(false).build());
                responseObserver.onCompleted();
                return;
            }

            ValidateTokenResponse.Builder builder = ValidateTokenResponse.newBuilder()
                    .setIsValid(true)
                    .setUserId(user.getId())
                    .setUsername(user.getUsername())
                    .addRoles(user.getRole());

            if (user.getDefaultCurrencyId() != null) {
                builder.setDefaultCurrencyId(user.getDefaultCurrencyId());
            }

            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            responseObserver.onNext(ValidateTokenResponse.newBuilder().setIsValid(false).build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void validateUser(UserRequest request, StreamObserver<UserResponse> responseObserver) {
        User user = userRepository.findById(request.getUserId()).orElse(null);
        if (user == null) {
            responseObserver.onNext(UserResponse.newBuilder().setExists(false).build());
            responseObserver.onCompleted();
            return;
        }

        UserResponse.Builder builder = UserResponse.newBuilder()
                .setExists(true)
                .setUserId(user.getId())
                .setUsername(user.getUsername())
                .setRole(user.getRole());

        if (user.getDefaultCurrencyId() != null) {
            builder.setDefaultCurrencyId(user.getDefaultCurrencyId());
        }

        responseObserver.onNext(builder.build());
        responseObserver.onCompleted();
    }
}
