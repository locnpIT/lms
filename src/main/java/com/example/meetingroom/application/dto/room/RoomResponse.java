package com.example.meetingroom.application.dto.room;

import com.example.meetingroom.domain.entity.Room;

public record RoomResponse(Long id, String name, String location, int capacity) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.id(), room.name(), room.location(), room.capacity());
    }
}
