package com.example.meetingroom.application.usecase;

import com.example.meetingroom.application.dto.RoomRequest;
import com.example.meetingroom.application.dto.RoomResponse;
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
public class CreateRoomUseCase {

    private final RoomRepository roomRepository;

    @Transactional
    public RoomResponse execute(RoomRequest request) {
        if (roomRepository.findByName(request.name()).isPresent()) {
            throw new BusinessException(ErrorCode.ROOM_NAME_DUPLICATED);
        }

        Room room = roomRepository.save(
                new Room(null, request.name(), request.location(), request.capacity()));
        log.info("Room created: roomId={}", room.id());
        return RoomResponse.from(room);
    }
}
