package com.example.meetingroom.domain.entity;

/**
 * Meeting room. {@code id} is null until the room is saved.
 */
public record Room(Long id, String name, String location, int capacity) {
}
