package com.xyz.carrentalservice.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import com.xyz.carrentalservice.domain.entity.Booking;
import com.xyz.carrentalservice.dto.response.BookingDetailsResponse;

/**
 * MapStruct 1.6.3 supports mapping to Java records via the canonical constructor.
 * Field names in BookingDetailsResponse must match Booking getter names.
 */
@Mapper(
	    componentModel = "spring",
	    unmappedTargetPolicy = ReportingPolicy.ERROR
	)
	public interface BookingMapper {

	    BookingDetailsResponse toBookingDetailsResponse(Booking entity);
	}
