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
    private final String title;
    private final String bookedBy;
    private final TimeSlot timeSlot;
    private BookingStatus status;

    public static Booking create(Long roomId, String title, String bookedBy, TimeSlot timeSlot, LocalDateTime now) {
        if (timeSlot.startTime().isBefore(now)) {
            throw new BusinessException(ErrorCode.BOOKING_IN_THE_PAST);
        }
        return new Booking(null, roomId, title, bookedBy, timeSlot, BookingStatus.CONFIRMED);
    }

    public void cancel() {
        if (status == BookingStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.BOOKING_ALREADY_CANCELLED);
        }
        status = BookingStatus.CANCELLED;
    }
}
