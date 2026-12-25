package com.example.meetingroom.domain.repository;

import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.TimeSlot;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository {

    Booking save(Booking booking);

    Optional<Booking> findById(Long id);

    /**
     * Filters bookings, ordered by start time.
     *
     * @param roomId null for all rooms
     * @param date   null for all dates
     */
    List<Booking> search(Long roomId, LocalDate date);

    /** Whether the room has an active booking overlapping the time slot */
    boolean existsOverlapping(Long roomId, TimeSlot timeSlot);

    /** Whether the room has an active booking ending after the given time */
    boolean existsActiveEndingAfter(Long roomId, LocalDateTime time);
}
