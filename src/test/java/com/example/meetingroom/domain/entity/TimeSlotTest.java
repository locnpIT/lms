package com.example.meetingroom.domain.entity;

import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotTest {

    @Test
    void acceptsStartBeforeEnd() {
        LocalDateTime start = LocalDateTime.parse("2030-01-10T09:00");

        TimeSlot timeSlot = new TimeSlot(start, start.plusHours(1));

        assertThat(timeSlot.startTime()).isEqualTo(start);
        assertThat(timeSlot.endTime()).isEqualTo(start.plusHours(1));
    }

    @ParameterizedTest
    @CsvSource({
            "2030-01-10T09:00, 2030-01-10T09:00",
            "2030-01-10T10:00, 2030-01-10T09:00"
    })
    void rejectsStartNotBeforeEnd(LocalDateTime start, LocalDateTime end) {
        assertThatThrownBy(() -> new TimeSlot(start, end))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TIME_RANGE);
    }
}
