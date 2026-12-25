package com.example.meetingroom.domain.repository;

import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    User save(User user);

    List<User> findAll();

    Optional<User> findById(Long id);

    /** Expects an email normalized by {@link User#normalizeEmail} */
    Optional<User> findByEmail(String email);

    boolean existsByRole(Role role);
}
