package com.example.meetingroom.domain.entity;

import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Room booking.
 */
@Getter
@AllArgsConstructor
public class Booking {

    /** Null until the booking is saved */
    private final Long id;
    private final Long roomId;
    /** Null for bookings created before user accounts existed */
    private final Long userId;
    private final String title;
    /** Name of the user at booking time */
    private final String bookedBy;
    private final TimeSlot timeSlot;
    private BookingStatus status;

    public static Booking create(
            Long roomId, Long userId, String title, String bookedBy, TimeSlot timeSlot, LocalDateTime now) {
        if (timeSlot.startTime().isBefore(now)) {
            throw new BusinessException(ErrorCode.BOOKING_IN_THE_PAST);
        }
        return new Booking(null, roomId, userId, title, bookedBy, timeSlot, BookingStatus.CONFIRMED);
    }

    public boolean isOwnedBy(Long otherUserId) {
        return userId != null && userId.equals(otherUserId);
    }

    public void cancel() {
        if (status == BookingStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.BOOKING_ALREADY_CANCELLED);
        }
        status = BookingStatus.CANCELLED;
    }
}
