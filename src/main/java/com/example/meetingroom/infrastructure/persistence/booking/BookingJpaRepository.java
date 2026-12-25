package com.example.meetingroom.infrastructure.persistence.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

interface BookingJpaRepository extends JpaRepository<BookingJpaEntity, Long> {

    /** The casts let PostgreSQL infer the type of null parameters */
    @Query("""
            select b from BookingJpaEntity b
            where (:roomId is null or b.roomId = :roomId)
              and (cast(:from as LocalDateTime) is null or b.endTime > :from)
              and (cast(:to as LocalDateTime) is null or b.startTime < :to)
            order by b.startTime, b.id
            """)
    List<BookingJpaEntity> search(Long roomId, LocalDateTime from, LocalDateTime to);

    /** Two half-open slots overlap when: start1 < end2 and end1 > start2 */
    @Query("""
            select count(b) > 0 from BookingJpaEntity b
            where b.roomId = :roomId
              and b.status = CONFIRMED
              and b.startTime < :endTime
              and b.endTime > :startTime
            """)
    boolean existsOverlapping(Long roomId, LocalDateTime startTime, LocalDateTime endTime);

    @Query("""
            select count(b) > 0 from BookingJpaEntity b
            where b.roomId = :roomId
              and b.status = CONFIRMED
              and b.endTime > :time
            """)
    boolean existsActiveEndingAfter(Long roomId, LocalDateTime time);
}
