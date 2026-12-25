package com.example.meetingroom.presentation.exception;

import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.TreeMap;

/**
 * The parent class already recognizes Spring MVC errors (malformed JSON, missing parameter, wrong method...),
 * this class only converts them to {@link ApiError}.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException ex) {
        log.warn("Business rule rejected the request: code={}", ex.getErrorCode());
        return ResponseEntity.status(toHttpStatus(ex.getErrorCode()))
                .body(new ApiError(ex.getErrorCode().name(), ex.getMessage()));
    }

    /** Missing, invalid or expired token */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleUnauthenticated(AuthenticationException ex) {
        log.debug("Unauthenticated request", ex);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(new ApiError("UNAUTHORIZED", "Please log in to continue"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiError("FORBIDDEN", "You do not have permission to do this"));
    }

    /** DB constraints catch conflicting data that the use case checks missed */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation", ex);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("DATA_CONFLICT", "Data conflicts with an existing record"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.internalServerError()
                .body(new ApiError("INTERNAL_ERROR", "Something went wrong, please try again later"));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fieldErrors = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.status(status)
                .body(new ApiError("VALIDATION_FAILED", "Invalid request data", fieldErrors));
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = body instanceof ProblemDetail problem ? problem.getDetail() : null;
        return ResponseEntity.status(status).headers(headers)
                .body(new ApiError(HttpStatus.valueOf(status.value()).name(), message));
    }

    private static HttpStatus toHttpStatus(ErrorCode errorCode) {
        return switch (errorCode) {
            case INVALID_CREDENTIALS -> HttpStatus.UNAUTHORIZED;
            case BOOKING_ACCESS_DENIED -> HttpStatus.FORBIDDEN;
            case ROOM_NOT_FOUND, BOOKING_NOT_FOUND, USER_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_TIME_RANGE, BOOKING_IN_THE_PAST -> HttpStatus.BAD_REQUEST;
            case ROOM_NAME_DUPLICATED, ROOM_HAS_UPCOMING_BOOKINGS,
                 BOOKING_TIME_CONFLICT, BOOKING_ALREADY_CANCELLED,
                 EMAIL_ALREADY_USED, CANNOT_CHANGE_OWN_ROLE -> HttpStatus.CONFLICT;
        };
    }
}
