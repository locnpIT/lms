package com.example.meetingroom.presentation.controller;

import com.example.meetingroom.application.dto.auth.LoginRequest;
import com.example.meetingroom.application.dto.auth.RegisterRequest;
import com.example.meetingroom.application.dto.auth.TokenResponse;
import com.example.meetingroom.application.dto.user.UserResponse;
import com.example.meetingroom.application.usecase.auth.LoginUseCase;
import com.example.meetingroom.application.usecase.user.CreateUserUseCase;
import com.example.meetingroom.domain.entity.Role;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final CreateUserUseCase createUserUseCase;
    private final LoginUseCase loginUseCase;

    /** Self-registration never grants more than the USER role */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return createUserUseCase.execute(request.email(), request.fullName(), request.password(), Role.USER);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return loginUseCase.execute(request);
    }
}
