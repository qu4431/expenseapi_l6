package org.example.expenseservice.dto;

import org.example.expenseservice.model.Category;

public record CategoryResponse(Long id, String name, Long userId, boolean isGlobal) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getUserId(), c.getUserId() == null);
    }
}
