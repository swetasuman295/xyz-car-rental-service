package com.xyz.carrentalservice.exception;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import lombok.extern.slf4j.Slf4j;

/**
 * Centralised exception → HTTP response mapping.
 * Uses Spring 6 RFC 7807 ProblemDetail — no custom envelope class needed.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final String BASE_URI = "https://xyz-car-rental.com/errors/";

    @ExceptionHandler(BookingNotFoundException.class)
    public ProblemDetail handleBookingNotFound(BookingNotFoundException ex) {
        log.warn("Booking not found: {}", ex.getMessage());
        return problem(HttpStatus.NOT_FOUND, "Booking Not Found", ex.getMessage(), "booking-not-found");
    }

    @ExceptionHandler(InvalidLicenseException.class)
    public ProblemDetail handleInvalidLicense(InvalidLicenseException ex) {
        log.warn("Invalid driving license: {}", ex.getMessage());
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Driving License", ex.getMessage(), "invalid-license");
    }

    @ExceptionHandler(BookingValidationException.class)
    public ProblemDetail handleBookingValidation(BookingValidationException ex) {
        log.warn("Booking validation failed: {}", ex.getMessage());
        return problem(HttpStatus.BAD_REQUEST, "Booking Validation Failed", ex.getMessage(), "validation-failed");
    }

    @ExceptionHandler(ExternalServiceException.class)
    public ProblemDetail handleExternalService(ExternalServiceException ex) {
        log.error("External service error: {}", ex.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "External Service Unavailable", ex.getMessage(), "service-unavailable");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getAllErrors().stream()
                .filter(FieldError.class::isInstance)
                .map(FieldError.class::cast)
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a));

        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation Error",
                "Request validation failed", "validation-error");
        problem.setProperty("fieldErrors", fieldErrors);
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred. Please try again later.", "internal-error");
    }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ProblemDetail handleNoResourceFound(
            org.springframework.web.servlet.resource.NoResourceFoundException ex) {
        log.debug("Static resource not found: {}", ex.getMessage());
        return problem(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), "not-found");
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail, String errorCode) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create(BASE_URI + errorCode));
        problem.setProperty("timestamp", Instant.now());
        String traceId = org.slf4j.MDC.get("traceId");
        if (traceId == null || traceId.isBlank()) {
            traceId = java.util.UUID.randomUUID().toString().replace("-", "");
        }
        problem.setProperty("traceId", traceId);
        return problem;
    }
}