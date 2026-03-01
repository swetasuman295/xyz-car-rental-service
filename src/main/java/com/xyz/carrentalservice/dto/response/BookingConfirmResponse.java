package com.xyz.carrentalservice.dto.response;

import java.util.UUID;

/**
 * Response DTO
 */
public record BookingConfirmResponse(UUID bookingId, String message) {
	public static BookingConfirmResponse of(UUID bookingId) {
		return new BookingConfirmResponse(bookingId, "Booking confirmed successfully");
	}
}
