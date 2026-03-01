package com.xyz.carrentalservice.validator;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

import com.xyz.carrentalservice.dto.request.BookingConfirmRequest;
import com.xyz.carrentalservice.exception.BookingValidationException;
import com.xyz.carrentalservice.exception.InvalidLicenseException;

import lombok.extern.slf4j.Slf4j;

/**
 * Validator class for booking requests.Contains method to validate reservation.
 */
@Slf4j
@Component
public class BookingValidator {

	private static final int MAX_RENTAL_DAYS = 30;
	private static final int MIN_LICENSE_AGE_YEARS = 1;
	private static final int LICENSE_VALIDITY_YEARS = 10;

	/**
	 *  Validates that the reservation period is valid 
	 */
	public void validateReservationPeriod(BookingConfirmRequest request) {
		if (!request.endDate().isAfter(request.startDate())) {
			throw new BookingValidationException("End date must be after start date.");
		}
		long days = ChronoUnit.DAYS.between(request.startDate(), request.endDate());
		log.debug("Rental period: {} days", days);
		if (days > MAX_RENTAL_DAYS) {
			throw new BookingValidationException("Rental period of %d days exceeds the maximum allowed of %d days."
					.formatted(days, MAX_RENTAL_DAYS));
		}
	}
	/**
	 * Validates the drivingf license based on expiry date and rental end date. 
	 * Checks if the licence is expired (during the rental period )
	 * Assumption: driving licenses are valid for 10 years (standard in most countries).
	 * Derived issueDate = expiryDate - 10 years.
	 */
	public void validateLicense(LocalDate expiryDate, LocalDate rentalEndDate) {
		if (expiryDate == null) {
			throw new InvalidLicenseException("License expiry date is missing.");
		}

		if (!expiryDate.isAfter(LocalDate.now())) {
			throw new InvalidLicenseException("Driving license expired on %s.".formatted(expiryDate));
		}

		LocalDate derivedIssueDate = expiryDate.minusYears(LICENSE_VALIDITY_YEARS);
		LocalDate minimumIssueDate = LocalDate.now().minusYears(MIN_LICENSE_AGE_YEARS);
		if (derivedIssueDate.isAfter(minimumIssueDate)) {
			throw new InvalidLicenseException("Driving license must be at least 1 year old. Estimated issue date: %s."
					.formatted(derivedIssueDate));
		}

		if (expiryDate.isBefore(rentalEndDate)) {
			throw new InvalidLicenseException(
					"Driving license (expires: %s) must be valid for the entire rental period (ends: %s)."
							.formatted(expiryDate, rentalEndDate));
		}

		log.debug("License valid — derived issue: {}, expires: {}, rental ends: {}", derivedIssueDate, expiryDate,
				rentalEndDate);
	}
}
