package com.example.meetingroom.application.usecase.booking;

import com.example.meetingroom.application.dto.booking.BookingResponse;
import com.example.meetingroom.application.security.CurrentUser;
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
    public BookingResponse execute(Long bookingId, CurrentUser currentUser) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKING_NOT_FOUND));

        if (!currentUser.isAdmin() && !booking.isOwnedBy(currentUser.id())) {
            throw new BusinessException(ErrorCode.BOOKING_ACCESS_DENIED);
        }

        booking.cancel();
        Booking savedBooking = bookingRepository.save(booking);
        log.info("Booking cancelled: bookingId={}, roomId={}, cancelledBy={}",
                bookingId, booking.getRoomId(), currentUser.id());
        return BookingResponse.from(savedBooking);
    }
}
