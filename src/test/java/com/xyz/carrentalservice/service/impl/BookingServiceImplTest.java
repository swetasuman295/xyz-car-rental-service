package com.xyz.carrentalservice.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.xyz.carrentalservice.domain.entity.Booking;
import com.xyz.carrentalservice.domain.enums.CarSegment;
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
import com.xyz.carrentalservice.validator.BookingValidator;

import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingServiceImpl")
class BookingServiceImplTest {

	@Mock
	private BookingRepository bookingRepository;

	@Mock
	private com.xyz.carrentalservice.generated.license.api.DefaultApi drivingLicenseApi;

	@Mock
	private com.xyz.carrentalservice.generated.pricing.api.DefaultApi carRentalPricingApi;

	@Mock
	private BookingValidator bookingValidator;

	@Mock
	private BookingMapper bookingMapper;

	@InjectMocks
	private BookingServiceImpl bookingService;

	private static final UUID BOOKING_ID = UUID.fromString("9ca907fb-c8f1-4fb9-8aa9-8ed47fbef369");

	@Nested
	@DisplayName("confirmBooking — Happy Path")
	class ConfirmBookingHappyPath {

		@Test
		@DisplayName("SMALL × 7 days = 209.93 — returns bookingId")
		void smallSegment7Days() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.SMALL, 29.99f);
			stubRepositorySave();

			BookingConfirmResponse response = bookingService.confirmBooking(request);

			assertThat(response.bookingId()).isEqualTo(BOOKING_ID);
		}

		@Test
		@DisplayName("MEDIUM × 7 days = 321.93 — price is correct")
		void mediumSegmentPriceVerification() {
			var request = bookingRequest(CarSegment.MEDIUM, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.MEDIUM, 45.99f);

			ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
			Booking savedBooking = buildBooking(CarSegment.MEDIUM, new BigDecimal("321.93"));
			when(bookingRepository.save(bookingCaptor.capture())).thenReturn(savedBooking);

			bookingService.confirmBooking(request);
			assertThat(bookingCaptor.getValue().getRentalPrice()).isEqualByComparingTo(new BigDecimal("321.93"));
		}

		@Test
		@DisplayName("LARGE × 7 days = 489.93 — price is correct")
		void largeSegmentPriceVerification() {
			var request = bookingRequest(CarSegment.LARGE, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.LARGE, 69.99f);

			ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
			Booking savedBooking = buildBooking(CarSegment.LARGE, new BigDecimal("489.93"));
			when(bookingRepository.save(bookingCaptor.capture())).thenReturn(savedBooking);

			bookingService.confirmBooking(request);

			assertThat(bookingCaptor.getValue().getRentalPrice()).isEqualByComparingTo(new BigDecimal("489.93"));
		}

		@Test
		@DisplayName("EXTRA_LARGE × 7 days = 699.93 — price is correct")
		void extraLargeSegmentPriceVerification() {
			var request = bookingRequest(CarSegment.EXTRA_LARGE, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.EXTRA_LARGE, 99.99f);

			ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
			Booking savedBooking = buildBooking(CarSegment.EXTRA_LARGE, new BigDecimal("699.93"));
			when(bookingRepository.save(bookingCaptor.capture())).thenReturn(savedBooking);

			bookingService.confirmBooking(request);

			assertThat(bookingCaptor.getValue().getRentalPrice()).isEqualByComparingTo(new BigDecimal("699.93"));
		}

		@Test
		@DisplayName("SMALL × 30 days = 899.70 — boundary pricing")
		void exactly30DaysPricing() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 5, 1));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.SMALL, 29.99f);

			ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
			Booking savedBooking = buildBooking(CarSegment.SMALL, new BigDecimal("899.70"));
			when(bookingRepository.save(bookingCaptor.capture())).thenReturn(savedBooking);

			bookingService.confirmBooking(request);

			assertThat(bookingCaptor.getValue().getRentalPrice()).isEqualByComparingTo(new BigDecimal("899.70"));
		}

		@Test
		@DisplayName("booking entity has correct customer name from license response")
		void customerNameFromLicenseResponse() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.SMALL, 29.99f);

			ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
			when(bookingRepository.save(bookingCaptor.capture()))
					.thenReturn(buildBooking(CarSegment.SMALL, new BigDecimal("209.93")));

			bookingService.confirmBooking(request);

			assertThat(bookingCaptor.getValue().getCustomerName()).isEqualTo("John Doe");
			assertThat(bookingCaptor.getValue().getLicenseNumber()).isEqualTo("DL123456789");
			assertThat(bookingCaptor.getValue().getCarSegment()).isEqualTo(CarSegment.SMALL);
		}

		@Test
		@DisplayName("validation is called before external API calls")
		void validationCalledFirst() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));
			stubPricingApi(CarSegment.SMALL, 29.99f);
			stubRepositorySave();

			bookingService.confirmBooking(request);
			verify(bookingValidator).validateReservationPeriod(request);
			verify(bookingValidator).validateLicense(LocalDate.of(2028, 6, 15), LocalDate.of(2026, 4, 8));
		}
	}

	@Nested
	@DisplayName("confirmBooking — Validation Failures")
	class ConfirmBookingValidationFailures {

		@Test
		@DisplayName("reservation period validation fails — external APIs never called")
		void reservationPeriodFails() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 5));

			doThrow(new com.xyz.carrentalservice.exception.BookingValidationException(
					"End date must be after start date.")).when(bookingValidator).validateReservationPeriod(request);

			assertThatThrownBy(() -> bookingService.confirmBooking(request))
					.isInstanceOf(com.xyz.carrentalservice.exception.BookingValidationException.class)
					.hasMessageContaining("End date must be after start date");
			verify(drivingLicenseApi, never()).licenseDetailsPost(any());
			verify(carRentalPricingApi, never()).rentalRatePost(any());
			verify(bookingRepository, never()).save(any());
		}

		@Test
		@DisplayName("license validation fails — pricing API never called")
		void licenseValidationFails() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2026, 6, 1));

			doThrow(new InvalidLicenseException("Driving license must be at least 1 year old.")).when(bookingValidator)
					.validateLicense(any(), any());

			assertThatThrownBy(() -> bookingService.confirmBooking(request))
					.isInstanceOf(InvalidLicenseException.class);
			verify(carRentalPricingApi, never()).rentalRatePost(any());
			verify(bookingRepository, never()).save(any());
		}
	}

	@Nested
	@DisplayName("confirmBooking — External API Failures")
	class ExternalApiFailures {

		@Test
		@DisplayName("license API returns 404 — throws InvalidLicenseException")
		void licenseApiNotFound() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));

			when(drivingLicenseApi.licenseDetailsPost(any()))
					.thenReturn(Mono.error(WebClientResponseException.create(404, "Not Found", null, null, null)));

			assertThatThrownBy(() -> bookingService.confirmBooking(request)).isInstanceOf(InvalidLicenseException.class)
					.hasMessageContaining("Driving license not found");

			verify(carRentalPricingApi, never()).rentalRatePost(any());
			verify(bookingRepository, never()).save(any());
		}

		@Test
		@DisplayName("license API returns 400 — throws InvalidLicenseException")
		void licenseApiBadRequest() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));

			when(drivingLicenseApi.licenseDetailsPost(any()))
					.thenReturn(Mono.error(WebClientResponseException.create(400, "Bad Request", null, null, null)));

			assertThatThrownBy(() -> bookingService.confirmBooking(request)).isInstanceOf(InvalidLicenseException.class)
					.hasMessageContaining("Invalid license number");
		}

		@Test
		@DisplayName("license API returns 500 — throws ExternalServiceException")
		void licenseApiServerError() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));

			when(drivingLicenseApi.licenseDetailsPost(any())).thenReturn(
					Mono.error(WebClientResponseException.create(500, "Internal Server Error", null, null, null)));

			assertThatThrownBy(() -> bookingService.confirmBooking(request))
					.isInstanceOf(ExternalServiceException.class).hasMessageContaining("DrivingLicenseAPI");

			verify(bookingRepository, never()).save(any());
		}

		@Test
		@DisplayName("pricing API returns 400 — throws ExternalServiceException")
		void pricingApiBadRequest() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));

			when(carRentalPricingApi.rentalRatePost(any()))
					.thenReturn(Mono.error(WebClientResponseException.create(400, "Bad Request", null, null, null)));

			assertThatThrownBy(() -> bookingService.confirmBooking(request))
					.isInstanceOf(ExternalServiceException.class).hasMessageContaining("CarRentalPricingAPI");

			verify(bookingRepository, never()).save(any());
		}

		@Test
		@DisplayName("pricing API returns 500 — throws ExternalServiceException")
		void pricingApiServerError() {
			var request = bookingRequest(CarSegment.SMALL, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8));
			stubLicenseApi("DL123456789", "John Doe", LocalDate.of(2028, 6, 15));

			when(carRentalPricingApi.rentalRatePost(any())).thenReturn(
					Mono.error(WebClientResponseException.create(500, "Internal Server Error", null, null, null)));

			assertThatThrownBy(() -> bookingService.confirmBooking(request))
					.isInstanceOf(ExternalServiceException.class).hasMessageContaining("CarRentalPricingAPI");

			verify(bookingRepository, never()).save(any());
		}
	}

	@Nested
	@DisplayName("getBookingDetails")
	class GetBookingDetails {

		@Test
		@DisplayName("existing booking — returns mapped response")
		void existingBooking() {
			var booking = buildBooking(CarSegment.MEDIUM, new BigDecimal("321.93"));
			var expectedResponse = new BookingDetailsResponse(BOOKING_ID, "DL123456789", "John Doe", 30,
					LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8), CarSegment.MEDIUM, new BigDecimal("321.93"));

			when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
			when(bookingMapper.toBookingDetailsResponse(booking)).thenReturn(expectedResponse);

			BookingDetailsResponse result = bookingService.getBookingDetails(BOOKING_ID);

			assertThat(result.bookingId()).isEqualTo(BOOKING_ID);
			assertThat(result.customerName()).isEqualTo("John Doe");
			assertThat(result.rentalPrice()).isEqualByComparingTo(new BigDecimal("321.93"));
			assertThat(result.carSegment()).isEqualTo(CarSegment.MEDIUM);
		}

		@Test
		@DisplayName("non-existent booking — throws BookingNotFoundException")
		void bookingNotFound() {
			when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> bookingService.getBookingDetails(BOOKING_ID))
					.isInstanceOf(BookingNotFoundException.class).hasMessageContaining(BOOKING_ID.toString());
		}

		@Test
		@DisplayName("repository is called with correct booking ID")
		void repositoryCalledWithCorrectId() {
			var booking = buildBooking(CarSegment.SMALL, new BigDecimal("209.93"));
			var response = new BookingDetailsResponse(BOOKING_ID, "DL123456789", "John Doe", 30,
					LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8), CarSegment.SMALL, new BigDecimal("209.93"));

			when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
			when(bookingMapper.toBookingDetailsResponse(booking)).thenReturn(response);

			bookingService.getBookingDetails(BOOKING_ID);

			verify(bookingRepository).findById(BOOKING_ID);
		}
	}
	
	private BookingConfirmRequest bookingRequest(CarSegment segment, LocalDate startDate, LocalDate endDate) {
		return new BookingConfirmRequest("DL123456789", 30, startDate, endDate, segment);
	}

	private void stubLicenseApi(String licenseNumber, String ownerName, LocalDate expiryDate) {
		LicenseResponse licenseResponse = new LicenseResponse();
		licenseResponse.setOwnerName(ownerName);
		licenseResponse.setExpiryDate(expiryDate);
		when(drivingLicenseApi.licenseDetailsPost(any(LicenseRequest.class))).thenReturn(Mono.just(licenseResponse));
	}

	private void stubPricingApi(CarSegment segment, float ratePerDay) {
		RateResponse rateResponse = new RateResponse();
		rateResponse.setRatePerDay(ratePerDay);
		when(carRentalPricingApi.rentalRatePost(any(RateRequest.class))).thenReturn(Mono.just(rateResponse));
	}

	private void stubRepositorySave() {
		when(bookingRepository.save(any(Booking.class)))
				.thenReturn(buildBooking(CarSegment.SMALL, new BigDecimal("209.93")));
	}

	private Booking buildBooking(CarSegment segment, BigDecimal price) {
		return Booking.builder().bookingId(BOOKING_ID).licenseNumber("DL123456789").customerName("John Doe").age(30)
				.startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2026, 4, 8)).carSegment(segment)
				.rentalPrice(price).build();
	}
}
