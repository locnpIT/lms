package com.example.meetingroom.application.usecase.auth;

import com.example.meetingroom.application.dto.auth.LoginRequest;
import com.example.meetingroom.application.dto.auth.TokenResponse;
import com.example.meetingroom.application.security.TokenIssuer;
import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.entity.User;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseTest {

    private static final String EMAIL = "an@example.com";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final User user = new User(1L, EMAIL, "An", passwordEncoder.encode("password123"), Role.USER);

    @Mock
    private UserRepository userRepository;
    @Mock
    private TokenIssuer tokenIssuer;

    private LoginUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new LoginUseCase(userRepository, passwordEncoder, tokenIssuer);
    }

    @Test
    void issuesTokenIgnoringEmailCase() {
        TokenResponse token = new TokenResponse("token", "Bearer", Instant.EPOCH);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(tokenIssuer.issue(user)).thenReturn(token);

        assertThat(useCase.execute(new LoginRequest("An@Example.com", "password123"))).isEqualTo(token);
    }

    @Test
    void rejectsWrongPassword() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        assertInvalidCredentials("wrong-password");
    }

    @Test
    void rejectsUnknownEmailWithTheSameError() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertInvalidCredentials("password123");
        assertInvalidCredentials("dummy-password");
    }

    private void assertInvalidCredentials(String password) {
        assertThatThrownBy(() -> useCase.execute(new LoginRequest(EMAIL, password)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        verifyNoInteractions(tokenIssuer);
    }
}
