package org.example.userservice.grpc;

import io.grpc.*;
import org.example.userservice.security.JwtService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class AuthServerInterceptor implements ServerInterceptor {

    public static final Metadata.Key<String> AUTH_HEADER =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);

    public static final Context.Key<JwtService.TokenClaims> CLAIMS_CTX_KEY =
            Context.key("jwt_claims");

    private final JwtService jwtService;

    private final Map<String, List<String>> methodRolesMap = Map.of(
            "auth.AuthService/ValidateUser", List.of("user", "auditor", "admin")
    );

    public AuthServerInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next
    ) {
        String fullMethodName = call.getMethodDescriptor().getFullMethodName();
        List<String> requiredRoles = methodRolesMap.getOrDefault(fullMethodName, List.of());

        String authValue = headers.get(AUTH_HEADER);
        if (!requiredRoles.isEmpty()) {
            if (authValue == null || !authValue.startsWith("Bearer ")) {
                call.close(Status.UNAUTHENTICATED.withDescription("Missing Bearer token in gRPC metadata"), new Metadata());
                return new ServerCall.Listener<>() {};
            }

            try {
                String token = authValue.substring(7).trim();
                JwtService.TokenClaims claims = jwtService.parseToken(token);
                if (!requiredRoles.contains(claims.role())) {
                    call.close(Status.PERMISSION_DENIED.withDescription("Access denied by gRPC RBAC Interceptor"), new Metadata());
                    return new ServerCall.Listener<>() {};
                }
                Context ctx = Context.current().withValue(CLAIMS_CTX_KEY, claims);
                return Contexts.interceptCall(ctx, call, headers, next);
            } catch (Exception ex) {
                call.close(Status.PERMISSION_DENIED.withDescription("Invalid or expired JWT in gRPC metadata"), new Metadata());
                return new ServerCall.Listener<>() {};
            }
        }

        return next.startCall(call, headers);
    }
}
