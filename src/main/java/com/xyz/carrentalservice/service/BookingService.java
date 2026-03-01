package com.xyz.carrentalservice.service;

import java.util.UUID;

import com.xyz.carrentalservice.dto.request.BookingConfirmRequest;
import com.xyz.carrentalservice.dto.response.BookingConfirmResponse;
import com.xyz.carrentalservice.dto.response.BookingDetailsResponse;

/**
 * Service Interface for handling booking operations such as confirming a booking and retrieving booking details.
 */
public interface BookingService {

    BookingConfirmResponse confirmBooking(BookingConfirmRequest request);

    BookingDetailsResponse getBookingDetails(UUID bookingId);
}
