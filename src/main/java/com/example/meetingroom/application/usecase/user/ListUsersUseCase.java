package com.example.meetingroom.application.usecase.user;

import com.example.meetingroom.application.dto.user.UserResponse;
import com.example.meetingroom.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListUsersUseCase {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<UserResponse> execute() {
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }
}
