package com.example.meetingroom.application.usecase.booking;

import com.example.meetingroom.application.dto.booking.BookingResponse;
import com.example.meetingroom.application.dto.booking.CreateBookingRequest;
import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.TimeSlot;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.BookingRepository;
import com.example.meetingroom.domain.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreateBookingUseCase {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    @Transactional
    public BookingResponse execute(CreateBookingRequest request, CurrentUser currentUser) {
        Long roomId = request.roomId();
        TimeSlot timeSlot = new TimeSlot(request.startTime(), request.endTime());
        Booking booking = Booking.create(
                roomId, currentUser.id(), request.title(), currentUser.fullName(), timeSlot, LocalDateTime.now(clock));
        log.info("Creating booking: roomId={}, userId={}, timeSlot={}", roomId, currentUser.id(), timeSlot);

        // The room must be locked BEFORE the overlap check: requests for the same room queue up here,
        // so a later request sees the booking just committed by the earlier one.
        roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));

        if (bookingRepository.existsOverlapping(roomId, timeSlot)) {
            throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT);
        }

        Booking savedBooking = bookingRepository.save(booking);
        log.info("Booking created: bookingId={}, roomId={}", savedBooking.getId(), roomId);
        return BookingResponse.from(savedBooking);
    }
}
