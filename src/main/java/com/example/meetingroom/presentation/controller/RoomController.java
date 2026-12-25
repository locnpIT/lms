package com.example.meetingroom.presentation.controller;

import com.example.meetingroom.application.dto.room.RoomAvailabilityResponse;
import com.example.meetingroom.application.dto.room.RoomRequest;
import com.example.meetingroom.application.dto.room.RoomResponse;
import com.example.meetingroom.application.usecase.room.CheckRoomAvailabilityUseCase;
import com.example.meetingroom.application.usecase.room.CreateRoomUseCase;
import com.example.meetingroom.application.usecase.room.DeleteRoomUseCase;
import com.example.meetingroom.application.usecase.room.ListRoomsUseCase;
import com.example.meetingroom.application.usecase.room.UpdateRoomUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final CreateRoomUseCase createRoomUseCase;
    private final UpdateRoomUseCase updateRoomUseCase;
    private final DeleteRoomUseCase deleteRoomUseCase;
    private final ListRoomsUseCase listRoomsUseCase;
    private final CheckRoomAvailabilityUseCase checkRoomAvailabilityUseCase;

    @GetMapping
    public List<RoomResponse> list() {
        return listRoomsUseCase.execute();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return createRoomUseCase.execute(request);
    }

    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return updateRoomUseCase.execute(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        deleteRoomUseCase.execute(id);
    }

    @GetMapping("/{id}/availability")
    public RoomAvailabilityResponse checkAvailability(
            @PathVariable Long id,
            @RequestParam LocalDateTime startTime,
            @RequestParam LocalDateTime endTime) {
        return checkRoomAvailabilityUseCase.execute(id, startTime, endTime);
    }
}
