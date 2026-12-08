package org.example.userservice.dto;

import org.example.userservice.model.User;

public record UserResponse(
        Long id,
        String username,
        String name,
        String role,
        Long defaultCurrencyId
) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getName(), u.getRole(), u.getDefaultCurrencyId());
    }
}
