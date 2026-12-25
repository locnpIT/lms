package com.example.meetingroom.application.dto;

import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.BookingStatus;

import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long roomId,
        String title,
        String bookedBy,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BookingStatus status
) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getRoomId(),
                booking.getTitle(),
                booking.getBookedBy(),
                booking.getTimeSlot().startTime(),
                booking.getTimeSlot().endTime(),
                booking.getStatus());
    }
}
