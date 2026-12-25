package com.example.meetingroom.application.usecase.booking;

import com.example.meetingroom.application.dto.booking.BookingResponse;
import com.example.meetingroom.domain.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ListBookingsUseCase {

    private final BookingRepository bookingRepository;

    /**
     * @param roomId null for all rooms
     * @param date   null for all dates
     */
    @Transactional(readOnly = true)
    public List<BookingResponse> execute(Long roomId, LocalDate date) {
        return bookingRepository.search(roomId, date).stream()
                .map(BookingResponse::from)
                .toList();
    }
}
