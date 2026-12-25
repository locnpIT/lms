package com.example.meetingroom.infrastructure.security;

import com.example.meetingroom.application.usecase.user.CreateUserUseCase;
import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Only an admin can grant the ADMIN role, so the first one has to come from configuration.
 * Runs before the web server accepts requests, so nobody can register the admin email first.
 */
@Slf4j
@Component
class FirstAdminInitializer implements SmartInitializingSingleton {

    private final UserRepository userRepository;
    private final CreateUserUseCase createUserUseCase;
    private final String email;
    private final String password;

    FirstAdminInitializer(
            UserRepository userRepository,
            CreateUserUseCase createUserUseCase,
            @Value("${app.admin.email}") String email,
            @Value("${app.admin.password}") String password) {
        this.userRepository = userRepository;
        this.createUserUseCase = createUserUseCase;
        this.email = email;
        this.password = password;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.warn("No admin account exists. Set ADMIN_EMAIL and ADMIN_PASSWORD, then restart to create one");
            return;
        }
        createUserUseCase.execute(email, "Administrator", password, Role.ADMIN);
    }
}
