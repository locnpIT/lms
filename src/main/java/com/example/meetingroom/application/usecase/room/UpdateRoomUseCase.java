package com.example.meetingroom.application.usecase.room;

import com.example.meetingroom.application.dto.room.RoomRequest;
import com.example.meetingroom.application.dto.room.RoomResponse;
import com.example.meetingroom.domain.entity.Room;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.domain.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateRoomUseCase {

    private final RoomRepository roomRepository;

    @Transactional
    public RoomResponse execute(Long roomId, RoomRequest request) {
        // Lock the room so we never update one that another request is deleting
        roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));

        boolean nameUsedByOtherRoom = roomRepository.findByName(request.name())
                .filter(other -> !other.id().equals(roomId))
                .isPresent();
        if (nameUsedByOtherRoom) {
            throw new BusinessException(ErrorCode.ROOM_NAME_DUPLICATED);
        }

        Room room = roomRepository.save(
                new Room(roomId, request.name(), request.location(), request.capacity()));
        log.info("Room updated: roomId={}", roomId);
        return RoomResponse.from(room);
    }
}
