package com.example.meetingroom.application.usecase;

import com.example.meetingroom.application.dto.BookingResponse;
import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CancelBookingUseCase {

    private final BookingRepository bookingRepository;

    @Transactional
    public BookingResponse execute(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND));

        booking.cancel();
        Booking savedBooking = bookingRepository.save(booking);
        log.info("Booking cancelled: bookingId={}, roomId={}", bookingId, booking.getRoomId());
        return BookingResponse.from(savedBooking);
    }
}
