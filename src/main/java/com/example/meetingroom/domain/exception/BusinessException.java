package com.example.meetingroom.domain.exception;

import lombok.Getter;

/**
 * Single exception for all business rule violations, distinguished by {@link ErrorCode}.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
