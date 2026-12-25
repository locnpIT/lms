package com.example.meetingroom.application.security;

import com.example.meetingroom.domain.entity.Role;

/**
 * The authenticated user making the request.
 */
public record CurrentUser(Long id, String email, String fullName, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
