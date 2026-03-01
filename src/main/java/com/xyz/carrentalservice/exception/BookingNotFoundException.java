package com.xyz.carrentalservice.exception;

public class BookingNotFoundException extends RuntimeException {
    public BookingNotFoundException(String bookingId) {
        super("Booking not found with ID: " + bookingId);
    }
}