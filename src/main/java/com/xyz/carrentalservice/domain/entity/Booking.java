package com.xyz.carrentalservice.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.xyz.carrentalservice.domain.enums.CarSegment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a car rental booking in system with details such as customer information,rental period,carsegment and price.
 */
@Entity
@Table(name = "car_rental_booking", indexes = {
		@Index(name = "idx_booking_license_number", columnList = "license_number"),
		@Index(name = "idx_booking_created_at", columnList = "created_at") })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "booking_id", updatable = false, nullable = false)
	private UUID bookingId;

	@Column(name = "license_number", nullable = false)
	private String licenseNumber;

	@Column(name = "customer_name", nullable = false)
	private String customerName;

	@Column(name = "age", nullable = false)
	private Integer age;

	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	@Column(name = "end_date", nullable = false)
	private LocalDate endDate;

	@Enumerated(EnumType.STRING)
	@Column(name = "car_segment", nullable = false)
	private CarSegment carSegment;

	@Column(name = "rental_price", nullable = false, precision = 10, scale = 2)
	private BigDecimal rentalPrice;

	@CreationTimestamp
	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private LocalDateTime updatedAt;
}
