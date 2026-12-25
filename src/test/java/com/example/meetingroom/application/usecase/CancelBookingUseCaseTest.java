package com.example.meetingroom.application.usecase;

import com.example.meetingroom.application.dto.BookingResponse;
import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.BookingStatus;
import com.example.meetingroom.domain.entity.TimeSlot;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CancelBookingUseCaseTest {

    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private CancelBookingUseCase useCase;

    @Test
    void cancelsConfirmedBooking() {
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking(BookingStatus.CONFIRMED)));
        when(bookingRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = useCase.execute(10L);

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void rejectsAlreadyCancelledBooking() {
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking(BookingStatus.CANCELLED)));

        assertThatThrownBy(() -> useCase.execute(10L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOKING_ALREADY_CANCELLED);
        verify(bookingRepository, never()).save(any());
    }

    private static Booking booking(BookingStatus status) {
        LocalDateTime start = LocalDateTime.parse("2030-01-10T09:00");
        return new Booking(10L, 1L, "Sprint planning", "An", new TimeSlot(start, start.plusHours(1)), status);
    }
}
