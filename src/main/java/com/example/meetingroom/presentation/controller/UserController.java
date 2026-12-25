package com.example.meetingroom.presentation.controller;

import com.example.meetingroom.application.dto.user.ChangeRoleRequest;
import com.example.meetingroom.application.dto.user.CreateUserRequest;
import com.example.meetingroom.application.dto.user.UserResponse;
import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.application.usecase.user.ChangeUserRoleUseCase;
import com.example.meetingroom.application.usecase.user.CreateUserUseCase;
import com.example.meetingroom.application.usecase.user.ListUsersUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin only, except {@code /me}. Access rules are in SecurityConfig.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final ListUsersUseCase listUsersUseCase;
    private final CreateUserUseCase createUserUseCase;
    private final ChangeUserRoleUseCase changeUserRoleUseCase;

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal CurrentUser currentUser) {
        return UserResponse.from(currentUser);
    }

    @GetMapping
    public List<UserResponse> list() {
        return listUsersUseCase.execute();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return createUserUseCase.execute(request.email(), request.fullName(), request.password(), request.role());
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(
            @PathVariable Long id,
            @Valid @RequestBody ChangeRoleRequest request,
            @AuthenticationPrincipal CurrentUser currentUser) {
        return changeUserRoleUseCase.execute(id, request.role(), currentUser);
    }
}
