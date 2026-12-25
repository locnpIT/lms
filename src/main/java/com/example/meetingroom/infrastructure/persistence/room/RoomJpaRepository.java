package com.example.meetingroom.infrastructure.persistence.room;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

interface RoomJpaRepository extends JpaRepository<RoomJpaEntity, Long> {

    /** PESSIMISTIC_WRITE issues a PostgreSQL row lock (SELECT ... FOR NO KEY UPDATE) */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RoomJpaEntity r where r.id = :id")
    Optional<RoomJpaEntity> findByIdForUpdate(Long id);

    @Query("select r from RoomJpaEntity r where lower(r.name) = lower(:name)")
    Optional<RoomJpaEntity> findByName(String name);
}
