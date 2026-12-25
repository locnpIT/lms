package com.example.meetingroom.application.usecase.room;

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
public class DeleteRoomUseCase {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    @Transactional
    public void execute(Long roomId) {
        // Same lock as CreateBookingUseCase: no new booking can slip in between the check and the delete
        roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));

        if (bookingRepository.existsActiveEndingAfter(roomId, LocalDateTime.now(clock))) {
            throw new BusinessException(ErrorCode.ROOM_HAS_UPCOMING_BOOKINGS);
        }

        roomRepository.deleteById(roomId);
        log.info("Room deleted: roomId={}", roomId);
    }
}
