package com.xyz.carrentalservice.validator;


import com.xyz.carrentalservice.domain.enums.CarSegment;
import com.xyz.carrentalservice.dto.request.BookingConfirmRequest;
import com.xyz.carrentalservice.exception.BookingValidationException;
import com.xyz.carrentalservice.exception.InvalidLicenseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("BookingValidator")
class BookingValidatorTest {

    private BookingValidator validator;

    @BeforeEach
    void setUp() {
        validator = new BookingValidator();
    }

    @Nested
    @DisplayName("validateReservationPeriod")
    class ValidateReservationPeriod {

        @Test
        @DisplayName("passes for valid 7-day rental")
        void valid7DayRental() {
            var request = request("DL123456789", 30,
                    LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 8), CarSegment.SMALL);
            assertThatNoException().isThrownBy(() -> validator.validateReservationPeriod(request));
        }

        @Test
        @DisplayName("passes for exactly 30 days — boundary")
        void exactly30Days() {
            var request = request("DL123456789", 30,
                    LocalDate.of(2026, 4, 1), LocalDate.of(2026, 5, 1), CarSegment.SMALL);
            assertThatNoException().isThrownBy(() -> validator.validateReservationPeriod(request));
        }

        @Test
        @DisplayName("fails for 31 days — exceeds maximum")
        void exceeds30Days() {
            var request = request("DL123456789", 30,
                    LocalDate.of(2026, 4, 1), LocalDate.of(2026, 5, 2), CarSegment.SMALL);
            assertThatThrownBy(() -> validator.validateReservationPeriod(request))
                    .isInstanceOf(BookingValidationException.class)
                    .hasMessageContaining("exceeds the maximum allowed of 30 days");
        }

        @Test
        @DisplayName("fails when end date equals start date — 0 days")
        void sameDates() {
            var request = request("DL123456789", 30,
                    LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 1), CarSegment.SMALL);
            assertThatThrownBy(() -> validator.validateReservationPeriod(request))
                    .isInstanceOf(BookingValidationException.class)
                    .hasMessageContaining("End date must be after start date");
        }

        @Test
        @DisplayName("fails when end date is before start date")
        void endBeforeStart() {
            var request = request("DL123456789", 30,
                    LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 5), CarSegment.SMALL);
            assertThatThrownBy(() -> validator.validateReservationPeriod(request))
                    .isInstanceOf(BookingValidationException.class)
                    .hasMessageContaining("End date must be after start date");
        }
    }


    @Nested
    @DisplayName("validateLicense")
    class ValidateLicense {

        @Test
        @DisplayName("passes for valid license — expiry 2028, covers rental ending 2026-04-08")
        void validLicense() {
            assertThatNoException().isThrownBy(() ->
                    validator.validateLicense(
                            LocalDate.of(2028, 6, 15),
                            LocalDate.of(2026, 4, 8)));
        }

        @Test
        @DisplayName("fails when expiry date is null")
        void nullExpiryDate() {
            assertThatThrownBy(() ->
                    validator.validateLicense(null, LocalDate.of(2026, 4, 8)))
                    .isInstanceOf(InvalidLicenseException.class)
                    .hasMessageContaining("expiry date is missing");
        }

        @Test
        @DisplayName("fails when license is already expired")
        void expiredLicense() {
           
            assertThatThrownBy(() ->
                    validator.validateLicense(
                            LocalDate.of(2025, 1, 1),
                            LocalDate.of(2026, 4, 8)))
                    .isInstanceOf(InvalidLicenseException.class)
                    .hasMessageContaining("expired on");
        }

        @Test
        @DisplayName("fails when license is too new — derived issue date less than 1 year ago")
        void licenseTooNew() {
            
            assertThatThrownBy(() ->
                    validator.validateLicense(
                            LocalDate.of(2036, 1, 1),
                            LocalDate.of(2026, 4, 8)))
                    .isInstanceOf(InvalidLicenseException.class)
                    .hasMessageContaining("at least 1 year old");
        }

        @Test
        @DisplayName("fails when license expires before rental end date")
        void licenseExpiresMidRental() {
            
            assertThatThrownBy(() ->
                    validator.validateLicense(
                            LocalDate.of(2026, 6, 1),
                            LocalDate.of(2026, 6, 15)))
                    .isInstanceOf(InvalidLicenseException.class)
                    .hasMessageContaining("must be valid for the entire rental period");
        }

        @Test
        @DisplayName("passes when license expires exactly on rental end date")
        void licenseExpiresExactlyOnRentalEnd() {
           
            assertThatNoException().isThrownBy(() ->
                    validator.validateLicense(
                            LocalDate.of(2026, 4, 8),
                            LocalDate.of(2026, 4, 8)));
        }

        @Test
        @DisplayName("DL_EXPIRING passes when rental ends before expiry")
        void dlExpiringPassesWhenRentalEndsBeforeExpiry() {
            assertThatNoException().isThrownBy(() ->
                    validator.validateLicense(
                            LocalDate.of(2026, 6, 1),
                            LocalDate.of(2026, 5, 28)));
        }
    }

  
    private BookingConfirmRequest request(String licenseNumber, int age,
            LocalDate start, LocalDate end, CarSegment segment) {
        return new BookingConfirmRequest(licenseNumber, age, start, end, segment);
    }
}
