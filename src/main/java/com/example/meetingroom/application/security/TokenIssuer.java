package com.example.meetingroom.application.security;

import com.example.meetingroom.application.dto.auth.TokenResponse;
import com.example.meetingroom.domain.entity.User;

/**
 * Keeps the token format (JWT) out of the use cases.
 */
public interface TokenIssuer {

    TokenResponse issue(User user);
}
