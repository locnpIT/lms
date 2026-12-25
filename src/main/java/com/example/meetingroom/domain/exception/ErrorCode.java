package com.example.meetingroom.domain.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Catalog of business errors. Holds no HTTP status: mapping to HTTP belongs to the presentation layer.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    ROOM_NOT_FOUND("Meeting room not found"),
    ROOM_NAME_DUPLICATED("Meeting room name already exists"),
    ROOM_HAS_UPCOMING_BOOKINGS("Room has bookings that have not ended and cannot be deleted"),

    BOOKING_NOT_FOUND("Booking not found"),
    BOOKING_TIME_CONFLICT("Room is already booked for this time slot"),
    BOOKING_ALREADY_CANCELLED("Booking is already cancelled"),
    BOOKING_ACCESS_DENIED("Only the owner or an admin can cancel this booking"),

    INVALID_TIME_RANGE("Start time must be before end time"),
    BOOKING_IN_THE_PAST("Cannot book a room in the past"),

    USER_NOT_FOUND("User not found"),
    EMAIL_ALREADY_USED("Email is already used"),
    INVALID_CREDENTIALS("Incorrect email or password"),
    CANNOT_CHANGE_OWN_ROLE("You cannot change your own role");

    private final String message;
}
