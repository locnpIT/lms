package com.example.meetingroom.application.dto.user;

import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.entity.User;

public record UserResponse(Long id, String email, String fullName, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }

    public static UserResponse from(CurrentUser user) {
        return new UserResponse(user.id(), user.email(), user.fullName(), user.role());
    }
}
