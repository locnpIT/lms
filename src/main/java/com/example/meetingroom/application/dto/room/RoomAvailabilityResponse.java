package com.example.meetingroom.application.dto.room;

import java.time.LocalDateTime;

public record RoomAvailabilityResponse(
        Long roomId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        boolean available
) {
}
