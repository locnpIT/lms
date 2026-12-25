package com.example.meetingroom.application.usecase.user;

import com.example.meetingroom.application.dto.user.UserResponse;
import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.entity.User;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared by self-registration (always USER), user creation by an admin, and the first admin at startup.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CreateUserUseCase {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse execute(String email, String fullName, String password, Role role) {
        if (userRepository.findByEmail(User.normalizeEmail(email)).isPresent()) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_USED);
        }

        User user = userRepository.save(
                User.create(email, fullName, passwordEncoder.encode(password), role));
        log.info("User created: userId={}, role={}", user.getId(), user.getRole());
        return UserResponse.from(user);
    }
}
