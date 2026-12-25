package com.example.meetingroom.integration;

import com.example.meetingroom.application.dto.BookingResponse;
import com.example.meetingroom.application.dto.CreateBookingRequest;
import com.example.meetingroom.application.dto.RoomRequest;
import com.example.meetingroom.application.dto.RoomResponse;
import com.example.meetingroom.application.usecase.CancelBookingUseCase;
import com.example.meetingroom.application.usecase.CheckRoomAvailabilityUseCase;
import com.example.meetingroom.application.usecase.CreateBookingUseCase;
import com.example.meetingroom.application.usecase.CreateRoomUseCase;
import com.example.meetingroom.application.usecase.DeleteRoomUseCase;
import com.example.meetingroom.application.usecase.ListBookingsUseCase;
import com.example.meetingroom.application.usecase.ListRoomsUseCase;
import com.example.meetingroom.application.usecase.UpdateRoomUseCase;
import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.TimeSlot;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the whole application against a real PostgreSQL. Skipped automatically when Docker is not available.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers(disabledWithoutDocker = true)
class BookingIntegrationTest {

    private static final LocalDateTime NINE = LocalDateTime.parse("2099-01-10T09:00");

    @Container
    @ServiceConnection
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private CreateRoomUseCase createRoom;
    @Autowired
    private UpdateRoomUseCase updateRoom;
    @Autowired
    private DeleteRoomUseCase deleteRoom;
    @Autowired
    private ListRoomsUseCase listRooms;
    @Autowired
    private CheckRoomAvailabilityUseCase checkAvailability;
    @Autowired
    private CreateBookingUseCase createBooking;
    @Autowired
    private CancelBookingUseCase cancelBooking;
    @Autowired
    private ListBookingsUseCase listBookings;
    @Autowired
    private BookingRepository bookingRepository;

    private Long roomId;

    @BeforeEach
    void setUp() {
        roomId = createRoom.execute(roomRequest(uniqueName())).id();
    }

    @Test
    void onlyOneOfManyConcurrentRequestsBooksTheRoom() throws Exception {
        int requestCount = 10;
        CountDownLatch startSignal = new CountDownLatch(1);
        Callable<String> attempt = () -> {
            startSignal.await();
            try {
                book(NINE, NINE.plusHours(1));
                return "SUCCESS";
            } catch (BusinessException ex) {
                return ex.getErrorCode().name();
            }
        };

        List<String> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(requestCount)) {
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < requestCount; i++) {
                futures.add(executor.submit(attempt));
            }
            startSignal.countDown();
            for (Future<String> future : futures) {
                results.add(future.get());
            }
        }

        // Every losing request must get the business error produced by the lock, not a DB constraint error
        assertThat(results).containsOnlyOnce("SUCCESS");
        assertThat(results).filteredOn("BOOKING_TIME_CONFLICT"::equals).hasSize(requestCount - 1);
        assertThat(listBookings.execute(roomId, null)).hasSize(1);
    }

    @Test
    void databaseRejectsOverlapEvenWhenUseCaseIsBypassed() {
        saveDirectly(NINE, NINE.plusHours(1));

        assertThatThrownBy(() -> saveDirectly(NINE.plusMinutes(30), NINE.plusHours(2)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_bookings_no_overlap");
    }

    @Test
    void rejectsPartialOverlapButAllowsAdjacentSlots() {
        book(NINE, NINE.plusHours(1));

        assertFails(() -> book(NINE.plusMinutes(59), NINE.plusHours(2)), ErrorCode.BOOKING_TIME_CONFLICT);
        assertFails(() -> book(NINE.minusHours(1), NINE.plusMinutes(1)), ErrorCode.BOOKING_TIME_CONFLICT);
        assertFails(() -> book(NINE.minusHours(1), NINE.plusHours(2)), ErrorCode.BOOKING_TIME_CONFLICT);

        book(NINE.minusHours(1), NINE);
        book(NINE.plusHours(1), NINE.plusHours(2));
        assertThat(listBookings.execute(roomId, null)).hasSize(3);
    }

    @Test
    void cancelledBookingFreesTheRoom() {
        BookingResponse booking = book(NINE, NINE.plusHours(1));
        assertThat(isAvailable()).isFalse();

        cancelBooking.execute(booking.id());

        assertThat(isAvailable()).isTrue();
        book(NINE, NINE.plusHours(1));
    }

    @Test
    void filtersBookingsByRoomAndDate() {
        BookingResponse first = book(NINE, NINE.plusHours(1));
        BookingResponse nextDay = book(NINE.plusDays(1), NINE.plusDays(1).plusHours(1));

        assertThat(listBookings.execute(roomId, null)).containsExactly(first, nextDay);
        assertThat(listBookings.execute(roomId, NINE.toLocalDate())).containsExactly(first);
        assertThat(listBookings.execute(null, null)).contains(first, nextDay);
    }

    @Test
    void updatesRoomAndRejectsDuplicatedName() {
        String otherName = uniqueName();
        createRoom.execute(roomRequest(otherName));

        RoomResponse updated = updateRoom.execute(roomId, new RoomRequest(uniqueName(), "Floor 9", 20));

        assertThat(listRooms.execute()).contains(updated);
        assertFails(() -> updateRoom.execute(roomId, roomRequest(otherName.toUpperCase())),
                ErrorCode.ROOM_NAME_DUPLICATED);
    }

    @Test
    void deletesRoomOnlyWhenNoUpcomingBooking() {
        BookingResponse booking = book(NINE, NINE.plusHours(1));
        assertFails(() -> deleteRoom.execute(roomId), ErrorCode.ROOM_HAS_UPCOMING_BOOKINGS);

        cancelBooking.execute(booking.id());
        deleteRoom.execute(roomId);

        assertThat(listRooms.execute()).extracting(RoomResponse::id).doesNotContain(roomId);
        assertThat(listBookings.execute(roomId, null)).hasSize(1);
        assertFails(() -> book(NINE, NINE.plusHours(1)), ErrorCode.ROOM_NOT_FOUND);
    }

    private BookingResponse book(LocalDateTime start, LocalDateTime end) {
        return createBooking.execute(new CreateBookingRequest(roomId, "Sprint planning", "An", start, end));
    }

    private void saveDirectly(LocalDateTime start, LocalDateTime end) {
        bookingRepository.save(Booking.create(roomId, "Direct", "An", new TimeSlot(start, end), NINE.minusDays(1)));
    }

    private boolean isAvailable() {
        return checkAvailability.execute(roomId, NINE, NINE.plusHours(1)).available();
    }

    private static void assertFails(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(expected);
    }

    private static RoomRequest roomRequest(String name) {
        return new RoomRequest(name, "Floor 3", 8);
    }

    private static String uniqueName() {
        return "room-" + UUID.randomUUID();
    }
}
