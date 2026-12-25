package com.example.meetingroom.infrastructure.persistence.booking;

import com.example.meetingroom.domain.entity.Booking;
import com.example.meetingroom.domain.entity.BookingStatus;
import com.example.meetingroom.domain.entity.TimeSlot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class BookingJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roomId;

    private Long userId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String bookedBy;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    static BookingJpaEntity from(Booking booking) {
        BookingJpaEntity entity = new BookingJpaEntity();
        entity.id = booking.getId();
        entity.roomId = booking.getRoomId();
        entity.userId = booking.getUserId();
        entity.title = booking.getTitle();
        entity.bookedBy = booking.getBookedBy();
        entity.startTime = booking.getTimeSlot().startTime();
        entity.endTime = booking.getTimeSlot().endTime();
        entity.status = booking.getStatus();
        return entity;
    }

    Booking toDomain() {
        return new Booking(id, roomId, userId, title, bookedBy, new TimeSlot(startTime, endTime), status);
    }
}
