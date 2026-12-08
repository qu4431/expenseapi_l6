package org.example.expenseservice.security;

import io.grpc.StatusRuntimeException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.expenseservice.grpc.JwtClientInterceptor;
import org.example.grpc.auth.AuthServiceGrpc;
import org.example.grpc.auth.ValidateTokenRequest;
import org.example.grpc.auth.ValidateTokenResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Component
public class GrpcAuthFilter extends OncePerRequestFilter {

    private final AuthServiceGrpc.AuthServiceBlockingStub authStub;

    public GrpcAuthFilter(AuthServiceGrpc.AuthServiceBlockingStub authStub) {
        this.authStub = authStub;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        try {
            if (header != null && header.startsWith("Bearer ")) {
                JwtClientInterceptor.setBearerToken(header);
                String rawToken = header.substring(7).trim();

                try {
                    ValidateTokenResponse res = authStub.validateToken(
                            ValidateTokenRequest.newBuilder().setToken(rawToken).build()
                    );

                    if (res.getIsValid()) {
                        String role = res.getRolesCount() > 0 ? res.getRoles(0) : "user";
                        Long defaultCurrencyId = res.getDefaultCurrencyId() > 0 ? res.getDefaultCurrencyId() : null;

                        AuthUser authUser = new AuthUser(res.getUserId(), res.getUsername(), role, defaultCurrencyId);
                        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(Locale.ROOT));

                        UsernamePasswordAuthenticationToken auth =
                                new UsernamePasswordAuthenticationToken(authUser, null, List.of(authority));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                } catch (StatusRuntimeException ex) {
                    SecurityContextHolder.clearContext();
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            JwtClientInterceptor.clear();
            SecurityContextHolder.clearContext();
        }
    }
}
