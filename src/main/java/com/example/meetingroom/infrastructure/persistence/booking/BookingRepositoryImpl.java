package com.example.meetingroom.infrastructure.persistence.booking;

import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.TimeSlot;
import com.example.meetingroom.domain.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
class BookingRepositoryImpl implements BookingRepository {

    private final BookingJpaRepository jpaRepository;

    @Override
    public Booking save(Booking booking) {
        return jpaRepository.save(BookingJpaEntity.from(booking)).toDomain();
    }

    @Override
    public Optional<Booking> findById(Long id) {
        return jpaRepository.findById(id).map(BookingJpaEntity::toDomain);
    }

    @Override
    public List<Booking> search(Long roomId, LocalDate date) {
        LocalDateTime from = date == null ? null : date.atStartOfDay();
        LocalDateTime to = date == null ? null : date.plusDays(1).atStartOfDay();
        return jpaRepository.search(roomId, from, to).stream()
                .map(BookingJpaEntity::toDomain)
                .toList();
    }

    @Override
    public boolean existsOverlapping(Long roomId, TimeSlot timeSlot) {
        return jpaRepository.existsOverlapping(roomId, timeSlot.startTime(), timeSlot.endTime());
    }

    @Override
    public boolean existsActiveEndingAfter(Long roomId, LocalDateTime time) {
        return jpaRepository.existsActiveEndingAfter(roomId, time);
    }
}
