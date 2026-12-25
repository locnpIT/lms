package com.example.meetingroom.application.usecase.booking;

import com.example.meetingroom.application.dto.booking.BookingResponse;
import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.BookingStatus;
import com.example.meetingroom.domain.entity.Role;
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

    private static final CurrentUser OWNER = new CurrentUser(5L, "an@example.com", "An", Role.USER);
    private static final CurrentUser OTHER_USER = new CurrentUser(6L, "binh@example.com", "Binh", Role.USER);
    private static final CurrentUser ADMIN = new CurrentUser(7L, "admin@example.com", "Admin", Role.ADMIN);

    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private CancelBookingUseCase useCase;

    @Test
    void cancelsConfirmedBooking() {
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking(BookingStatus.CONFIRMED)));
        when(bookingRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = useCase.execute(10L, OWNER);

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void rejectsAlreadyCancelledBooking() {
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking(BookingStatus.CANCELLED)));

        assertThatThrownBy(() -> useCase.execute(10L, OWNER))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOKING_ALREADY_CANCELLED);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsUserWhoDoesNotOwnTheBooking() {
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking(BookingStatus.CONFIRMED)));

        assertThatThrownBy(() -> useCase.execute(10L, OTHER_USER))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOKING_ACCESS_DENIED);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void adminCancelsBookingOfAnotherUser() {
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking(BookingStatus.CONFIRMED)));
        when(bookingRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(useCase.execute(10L, ADMIN).status()).isEqualTo(BookingStatus.CANCELLED);
    }

    private static Booking booking(BookingStatus status) {
        LocalDateTime start = LocalDateTime.parse("2030-01-10T09:00");
        return new Booking(10L, 1L, OWNER.id(), "Sprint planning", "An", new TimeSlot(start, start.plusHours(1)), status);
    }
}
