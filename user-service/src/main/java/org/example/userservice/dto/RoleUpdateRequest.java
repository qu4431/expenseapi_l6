package org.example.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RoleUpdateRequest(
        @NotBlank(message = "Role is required")
        @Pattern(regexp = "user|auditor|admin", message = "Role must be one of: user, auditor, admin")
        String role
) {}
