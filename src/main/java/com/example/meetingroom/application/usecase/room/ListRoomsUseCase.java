package com.example.meetingroom.application.usecase.room;

import com.example.meetingroom.application.dto.room.RoomResponse;
import com.example.meetingroom.domain.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListRoomsUseCase {

    private final RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public List<RoomResponse> execute() {
        return roomRepository.findAll().stream()
                .map(RoomResponse::from)
                .toList();
    }
}
