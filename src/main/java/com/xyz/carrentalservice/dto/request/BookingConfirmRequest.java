package com.xyz.carrentalservice.dto.request;

import java.time.LocalDate;

import com.xyz.carrentalservice.domain.enums.CarSegment;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;


/**
 * DTO for booking confirmation request
 */
public record BookingConfirmRequest(

	    @NotBlank(message = "Driving license number is required")
	    @Size(min = 5, max = 20, message = "License number must be between 5 and 20 characters")
	    String licenseNumber,

	    @NotNull(message = "Age is required")
	    @Min(value = 18, message = "Customer must be at least 18 years old")
	    @Max(value = 120, message = "Age value is not valid")
	    Integer age,

	    @NotNull(message = "Reservation start date is required")
	    @FutureOrPresent(message = "Start date must be today or in the future")
	    LocalDate startDate,

	    @NotNull(message = "Reservation end date is required")
	    @Future(message = "End date must be in the future")
	    LocalDate endDate,

	    @NotNull(message = "Car segment is required")
	    CarSegment carSegment

	) {}
