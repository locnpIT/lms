package com.example.meetingroom.domain.entity;

import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;

import java.time.LocalDateTime;

/**
 * Half-open time slot [startTime, endTime): 09:00-10:00 and 10:00-11:00 do not
 * overlap.
 */
public record TimeSlot(LocalDateTime startTime, LocalDateTime endTime) {

    public TimeSlot {
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE);
        }
    }
}
