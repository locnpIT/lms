package com.example.meetingroom.application.dto.room;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Shared by room creation and update because both take the same data.
 */
public record RoomRequest(
        @NotBlank(message = "Room name is required")
        @Size(max = 100, message = "Room name must be at most 100 characters")
        String name,

        @Size(max = 255, message = "Location must be at most 255 characters")
        String location,

        @NotNull(message = "Capacity is required")
        @Positive(message = "Capacity must be greater than 0")
        Integer capacity
) {
}
