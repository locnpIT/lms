package com.example.meetingroom.infrastructure.persistence.room;

import com.example.meetingroom.domain.entity.Room;
import com.example.meetingroom.domain.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
class RoomRepositoryImpl implements RoomRepository {

    private final RoomJpaRepository jpaRepository;

    @Override
    public Room save(Room room) {
        return jpaRepository.save(RoomJpaEntity.from(room)).toDomain();
    }

    @Override
    public List<Room> findAll() {
        return jpaRepository.findAll(Sort.by("name")).stream()
                .map(RoomJpaEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<Room> findById(Long id) {
        return jpaRepository.findById(id).map(RoomJpaEntity::toDomain);
    }

    @Override
    public Optional<Room> findByIdForUpdate(Long id) {
        return jpaRepository.findByIdForUpdate(id).map(RoomJpaEntity::toDomain);
    }

    @Override
    public Optional<Room> findByName(String name) {
        return jpaRepository.findByName(name).map(RoomJpaEntity::toDomain);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }
}
