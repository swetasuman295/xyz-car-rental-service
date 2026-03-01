package com.xyz.carrentalservice.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import com.xyz.carrentalservice.dto.request.BookingConfirmRequest;
import com.xyz.carrentalservice.dto.response.BookingConfirmResponse;
import com.xyz.carrentalservice.dto.response.BookingDetailsResponse;
import com.xyz.carrentalservice.service.BookingService;

@Slf4j
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Car Rental Bookings", description = "Confirm and retrieve car rental bookings")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping(
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Confirm a car rental booking",
        description = "Validates license, fetches daily rate, calculates total price, and persists the booking."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Booking confirmed",
            content = @Content(schema = @Schema(implementation = BookingConfirmResponse.class))),
        @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "422", description = "Invalid or expired driving license",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "503", description = "External service unavailable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public BookingConfirmResponse confirmBooking(@Valid @RequestBody BookingConfirmRequest request) {
        log.info("POST /api/v1/bookings — license: {}", request.licenseNumber());
        return bookingService.confirmBooking(request);
    }

    @GetMapping(
        value = "/{bookingId}",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Retrieve booking details by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Booking found",
            content = @Content(schema = @Schema(implementation = BookingDetailsResponse.class))),
        @ApiResponse(responseCode = "404", description = "Booking not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public BookingDetailsResponse getBookingDetails(
        @Parameter(description = "Booking UUID", required = true)
        @PathVariable UUID bookingId
    ) {
        log.info("GET /api/v1/bookings/{}", bookingId);
        return bookingService.getBookingDetails(bookingId);
    }
}
