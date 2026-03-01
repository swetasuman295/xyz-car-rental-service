package com.xyz.carrentalservice.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.xyz.carrentalservice.domain.entity.Booking;
import com.xyz.carrentalservice.dto.request.BookingConfirmRequest;
import com.xyz.carrentalservice.dto.response.BookingConfirmResponse;
import com.xyz.carrentalservice.dto.response.BookingDetailsResponse;
import com.xyz.carrentalservice.exception.BookingNotFoundException;
import com.xyz.carrentalservice.exception.ExternalServiceException;
import com.xyz.carrentalservice.exception.InvalidLicenseException;
import com.xyz.carrentalservice.generated.license.model.LicenseRequest;
import com.xyz.carrentalservice.generated.license.model.LicenseResponse;
import com.xyz.carrentalservice.generated.pricing.model.RateRequest;
import com.xyz.carrentalservice.generated.pricing.model.RateResponse;
import com.xyz.carrentalservice.mapper.BookingMapper;
import com.xyz.carrentalservice.repository.BookingRepository;
import com.xyz.carrentalservice.service.BookingService;
import com.xyz.carrentalservice.validator.BookingValidator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of Service layer for booking operation. handles business logic for confirming booking and retrieving details.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

	private final BookingRepository bookingRepository;

	private final com.xyz.carrentalservice.generated.license.api.DefaultApi drivingLicenseApi;
	private final com.xyz.carrentalservice.generated.pricing.api.DefaultApi carRentalPricingApi;

	private final BookingValidator bookingValidator;
	private final BookingMapper bookingMapper;

	@Override
	@Transactional
	public BookingConfirmResponse confirmBooking(BookingConfirmRequest request) {
		log.info("Confirming booking — license: {}, segment: {}, {} to {}", request.licenseNumber(),
				request.carSegment(), request.startDate(), request.endDate());
		bookingValidator.validateReservationPeriod(request);
		LicenseResponse license = fetchLicenseDetails(request.licenseNumber());
		bookingValidator.validateLicense(license.getExpiryDate(), request.endDate());

		RateResponse rate = fetchRentalRate(request.carSegment().name());

		long days = ChronoUnit.DAYS.between(request.startDate(), request.endDate());
		BigDecimal totalPrice = BigDecimal.valueOf(rate.getRatePerDay()).multiply(BigDecimal.valueOf(days)).setScale(2,
				RoundingMode.HALF_UP);

		log.info("Price: {} days × {} = {}", days, rate.getRatePerDay(), totalPrice);

		var entity = Booking.builder().licenseNumber(request.licenseNumber()).customerName(license.getOwnerName())
				.age(request.age()).startDate(request.startDate()).endDate(request.endDate())
				.carSegment(request.carSegment()).rentalPrice(totalPrice).build();
		log.info("Persisting carSegment='{}'", entity.getCarSegment());
		var saved = bookingRepository.save(entity);
		log.info("Booking saved — ID: {}", saved.getBookingId());
		return BookingConfirmResponse.of(saved.getBookingId());
	}

	@Override
	@Transactional(readOnly = true)
	public BookingDetailsResponse getBookingDetails(UUID bookingId) {
		log.info("Retrieving booking — ID: {}", bookingId);
		return bookingRepository.findById(bookingId).map(bookingMapper::toBookingDetailsResponse)
				.orElseThrow(() -> new BookingNotFoundException(bookingId.toString()));
	}

	private LicenseResponse fetchLicenseDetails(String licenseNumber) {
		var req = new LicenseRequest();
		req.setLicenseNumber(licenseNumber);

		return drivingLicenseApi.licenseDetailsPost(req)
				.onErrorMap(WebClientResponseException.NotFound.class,
						ex -> new InvalidLicenseException("Driving license not found: " + licenseNumber))
				.onErrorMap(WebClientResponseException.BadRequest.class,
						ex -> new InvalidLicenseException("Invalid license number: " + licenseNumber))
				.onErrorMap(
						ex -> ex instanceof WebClientResponseException wce && wce.getStatusCode().is5xxServerError(),
						ex -> new ExternalServiceException("DrivingLicenseAPI",
								"Server error: " + ((WebClientResponseException) ex).getStatusCode()))
				.block();
	}

	/**
	 * Calls DefaultApi.rentalRatePost()
	 */
	private RateResponse fetchRentalRate(String category) {
		var req = new RateRequest();
		req.setCategory(RateRequest.CategoryEnum.fromValue(category));

		return carRentalPricingApi.rentalRatePost(req)
				.onErrorMap(WebClientResponseException.BadRequest.class,
						ex -> new ExternalServiceException("CarRentalPricingAPI", "Invalid category: " + category))
				.onErrorMap(
						ex -> ex instanceof WebClientResponseException wce && wce.getStatusCode().is5xxServerError(),
						ex -> new ExternalServiceException("CarRentalPricingAPI",
								"Server error: " + ((WebClientResponseException) ex).getStatusCode()))
				.block();
	}
}
