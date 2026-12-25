package com.example.meetingroom.application.dto.user;

/**
 * ASCII only because BCrypt accepts at most 72 bytes and non-ASCII characters take several bytes each.
 */
public final class PasswordRule {

    public static final String REGEX = "[\\x20-\\x7E]{8,72}";
    public static final String MESSAGE = "Password must be 8 to 72 characters: unaccented letters, digits or symbols";

    private PasswordRule() {
    }
}
