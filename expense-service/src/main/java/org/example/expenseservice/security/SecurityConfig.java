package org.example.expenseservice.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final GrpcAuthFilter grpcAuthFilter;

    public SecurityConfig(GrpcAuthFilter grpcAuthFilter) {
        this.grpcAuthFilter = grpcAuthFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.getWriter().write("{\"error\":\"unauthorized\",\"message\":\"Valid Bearer token is required\"}");
                        })
                        .accessDeniedHandler((req, res, deniedEx) -> {
                            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.getWriter().write("{\"error\":\"forbidden\",\"message\":\"Access denied: insufficient privileges\"}");
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/healthz/live", "/healthz/ready").permitAll()
                        .requestMatchers(HttpMethod.POST, "/category/global").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/category").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/record").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/currency").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/currency/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(grpcAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
