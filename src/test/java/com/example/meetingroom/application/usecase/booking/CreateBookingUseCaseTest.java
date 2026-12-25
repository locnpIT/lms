package com.example.meetingroom.application.usecase.booking;

import com.example.meetingroom.application.dto.booking.BookingResponse;
import com.example.meetingroom.application.dto.booking.CreateBookingRequest;
import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.BookingStatus;
import com.example.meetingroom.domain.entity.Role;
import com.example.meetingroom.domain.entity.Room;
import com.example.meetingroom.domain.entity.TimeSlot;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.BookingRepository;
import com.example.meetingroom.domain.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateBookingUseCaseTest {

    private static final Long ROOM_ID = 1L;
    private static final CurrentUser AN = new CurrentUser(5L, "an@example.com", "An", Role.USER);
    private static final LocalDateTime NOW = LocalDateTime.parse("2030-01-10T08:00");
    private static final LocalDateTime START = NOW.plusHours(1);
    private static final LocalDateTime END = NOW.plusHours(2);

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private BookingRepository bookingRepository;

    private CreateBookingUseCase useCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        useCase = new CreateBookingUseCase(roomRepository, bookingRepository, clock);
    }

    @Test
    void createsConfirmedBookingWhenRoomIsFree() {
        givenRoomExists();
        when(bookingRepository.existsOverlapping(ROOM_ID, new TimeSlot(START, END))).thenReturn(false);
        when(bookingRepository.save(any())).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            return new Booking(10L, booking.getRoomId(), booking.getUserId(), booking.getTitle(),
                    booking.getBookedBy(), booking.getTimeSlot(), booking.getStatus());
        });

        BookingResponse response = useCase.execute(request(START, END), AN);

        assertThat(response).isEqualTo(new BookingResponse(
                10L, ROOM_ID, 5L, "Sprint planning", "An", START, END, BookingStatus.CONFIRMED));
    }

    @Test
    void locksRoomBeforeCheckingOverlap() {
        givenRoomExists();
        when(bookingRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        useCase.execute(request(START, END), AN);

        InOrder inOrder = inOrder(roomRepository, bookingRepository);
        inOrder.verify(roomRepository).findByIdForUpdate(ROOM_ID);
        inOrder.verify(bookingRepository).existsOverlapping(any(), any());
        inOrder.verify(bookingRepository).save(any());
    }

    @Test
    void rejectsOverlappingBooking() {
        givenRoomExists();
        when(bookingRepository.existsOverlapping(ROOM_ID, new TimeSlot(START, END))).thenReturn(true);

        assertRejected(request(START, END), ErrorCode.BOOKING_TIME_CONFLICT);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsUnknownRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.empty());

        assertRejected(request(START, END), ErrorCode.ROOM_NOT_FOUND);
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsEndBeforeStartWithoutTouchingDatabase() {
        assertRejected(request(END, START), ErrorCode.INVALID_TIME_RANGE);
        verifyNoInteractions(roomRepository, bookingRepository);
    }

    @Test
    void rejectsStartInThePastWithoutTouchingDatabase() {
        assertRejected(request(NOW.minusMinutes(1), END), ErrorCode.BOOKING_IN_THE_PAST);
        verifyNoInteractions(roomRepository, bookingRepository);
    }

    private void givenRoomExists() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(new Room(ROOM_ID, "Sakura", "Floor 3", 8)));
    }

    private void assertRejected(CreateBookingRequest request, ErrorCode expected) {
        assertThatThrownBy(() -> useCase.execute(request, AN))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(expected);
    }

    private static CreateBookingRequest request(LocalDateTime start, LocalDateTime end) {
        return new CreateBookingRequest(ROOM_ID, "Sprint planning", start, end);
    }
}
