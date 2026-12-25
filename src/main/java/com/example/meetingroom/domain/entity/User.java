package com.example.meetingroom.domain.entity;

import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Locale;

/**
 * User account. Deliberately has no toString so the password hash cannot leak into logs.
 */
@Getter
@AllArgsConstructor
public class User {

    /** Null until the user is saved */
    private final Long id;
    private final String email;
    private final String fullName;
    private final String passwordHash;
    private Role role;

    public static User create(String email, String fullName, String passwordHash, Role role) {
        return new User(null, normalizeEmail(email), fullName, passwordHash, role);
    }

    public static String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    /** Admins cannot change their own role, so they cannot lock themselves out by mistake */
    public void changeRole(Role newRole, Long changedByUserId) {
        if (id.equals(changedByUserId)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_OWN_ROLE);
        }
        role = newRole;
    }
}
