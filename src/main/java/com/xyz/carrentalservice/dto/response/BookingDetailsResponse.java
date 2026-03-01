package com.xyz.carrentalservice.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.xyz.carrentalservice.domain.enums.CarSegment;

public record BookingDetailsResponse(
	    UUID bookingId,
	    String licenseNumber,
	    String customerName,
	    Integer age,
	    LocalDate startDate,
	    LocalDate endDate,
	    CarSegment carSegment,
	    BigDecimal rentalPrice
	) {}