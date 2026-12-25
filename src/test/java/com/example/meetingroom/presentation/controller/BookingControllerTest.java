package com.example.meetingroom.presentation.controller;

import com.example.meetingroom.application.usecase.booking.CancelBookingUseCase;
import com.example.meetingroom.application.usecase.booking.CreateBookingUseCase;
import com.example.meetingroom.application.usecase.booking.ListBookingsUseCase;
import com.example.meetingroom.domain.exception.BusinessException;
import com.example.meetingroom.domain.exception.ErrorCode;
import com.example.meetingroom.infrastructure.security.CurrentUserConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Request validation and error format only. Security is covered by SecurityIntegrationTest.
 */
@WebMvcTest(BookingController.class)
@AutoConfigureMockMvc(addFilters = false)
class BookingControllerTest {

    private static final String VALID_BODY = """
            {"roomId": 1, "title": "Sprint planning",
             "startTime": "2030-01-10T09:00:00", "endTime": "2030-01-10T10:00:00"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CreateBookingUseCase createBookingUseCase;
    @MockitoBean
    private CancelBookingUseCase cancelBookingUseCase;
    @MockitoBean
    private ListBookingsUseCase listBookingsUseCase;
    /** Picked up by the MVC slice because it is a Converter */
    @MockitoBean
    private CurrentUserConverter currentUserConverter;

    @Test
    void returns400WithFieldErrorsWhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{\"title\": \" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.roomId").exists())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.startTime").exists());
        verifyNoInteractions(createBookingUseCase);
    }

    @Test
    void returns400WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void returns400WhenDateParameterIsInvalid() throws Exception {
        mockMvc.perform(get("/api/bookings").param("date", "10-01-2030"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void returns409WhenRoomIsAlreadyBooked() throws Exception {
        when(createBookingUseCase.execute(any(), any()))
                .thenThrow(new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT));

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_TIME_CONFLICT"));
    }
}
