package com.example.meetingroom.application.usecase.user;

import com.example.meetingroom.application.dto.user.UserResponse;
import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.entity.User;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChangeUserRoleUseCase {

    private final UserRepository userRepository;

    @Transactional
    public UserResponse execute(Long userId, Role newRole, CurrentUser currentUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        user.changeRole(newRole, currentUser.id());
        User savedUser = userRepository.save(user);
        log.info("User role changed: userId={}, role={}, changedBy={}", userId, newRole, currentUser.id());
        return UserResponse.from(savedUser);
    }
}
