package com.example.meetingroom.infrastructure.persistence.room;

import com.example.meetingroom.domain.entity.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SoftDelete;

/**
 * Soft delete keeps the booking history: Hibernate turns DELETE into UPDATE and filters out deleted rooms.
 */
@Entity
@Table(name = "rooms")
@SoftDelete(columnName = "deleted")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class RoomJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String location;

    @Column(nullable = false)
    private int capacity;

    static RoomJpaEntity from(Room room) {
        RoomJpaEntity entity = new RoomJpaEntity();
        entity.id = room.id();
        entity.name = room.name();
        entity.location = room.location();
        entity.capacity = room.capacity();
        return entity;
    }

    Room toDomain() {
        return new Room(id, name, location, capacity);
    }
}
