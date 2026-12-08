package org.example.userservice.security;

public record AuthUser(Long id, String username, String role) {
    public boolean isUser() {
        return "user".equalsIgnoreCase(role);
    }
}
