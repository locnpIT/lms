package com.example.meetingroom.application.usecase.room;

import com.example.meetingroom.application.dto.room.RoomAvailabilityResponse;
import com.example.meetingroom.domain.entity.TimeSlot;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.BookingRepository;
import com.example.meetingroom.domain.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * The result is only a snapshot at call time and does not reserve the room.
 */
@Service
@RequiredArgsConstructor
public class CheckRoomAvailabilityUseCase {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    @Transactional(readOnly = true)
    public RoomAvailabilityResponse execute(Long roomId, LocalDateTime startTime, LocalDateTime endTime) {
        TimeSlot timeSlot = new TimeSlot(startTime, endTime);
        if (roomRepository.findById(roomId).isEmpty()) {
            throw new BusinessException(ErrorCode.ROOM_NOT_FOUND);
        }

        boolean available = !bookingRepository.existsOverlapping(roomId, timeSlot);
        return new RoomAvailabilityResponse(roomId, startTime, endTime, available);
    }
}
