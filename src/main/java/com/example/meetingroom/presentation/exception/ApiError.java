package com.example.meetingroom.presentation.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Uniform error format of the API.
 *
 * @param fieldErrors errors per field, present only when request validation fails
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, Map<String, String> fieldErrors) {

    public ApiError(String code, String message) {
        this(code, message, null);
    }
}
