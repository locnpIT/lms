package com.example.meetingroom.domain.repository;

import com.example.meetingroom.domain.entity.Room;

import java.util.List;
import java.util.Optional;

/**
 * Only deals with rooms that are not deleted.
 */
public interface RoomRepository {

    Room save(Room room);

    List<Room> findAll();

    Optional<Room> findById(Long id);

    /**
     * Reads and locks the room until the transaction ends. Other transactions locking the same room must wait.
     */
    Optional<Room> findByIdForUpdate(Long id);

    /** Case-insensitive lookup by name */
    Optional<Room> findByName(String name);

    void deleteById(Long id);
}
