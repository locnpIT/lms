package com.example.meetingroom.application.dto.user;

import com.example.meetingroom.domain.entity.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(
        @NotNull(message = "Role is required")
        Role role
) {
}
