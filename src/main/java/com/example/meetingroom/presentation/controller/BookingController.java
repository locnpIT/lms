package com.example.meetingroom.presentation.controller;

import com.example.meetingroom.application.dto.BookingResponse;
import com.example.meetingroom.application.dto.CreateBookingRequest;
import com.example.meetingroom.application.usecase.CancelBookingUseCase;
import com.example.meetingroom.application.usecase.CreateBookingUseCase;
import com.example.meetingroom.application.usecase.ListBookingsUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final CreateBookingUseCase createBookingUseCase;
    private final CancelBookingUseCase cancelBookingUseCase;
    private final ListBookingsUseCase listBookingsUseCase;

    @GetMapping
    public List<BookingResponse> list(
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) LocalDate date) {
        return listBookingsUseCase.execute(roomId, date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
        return createBookingUseCase.execute(request);
    }

    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id) {
        return cancelBookingUseCase.execute(id);
    }
}
