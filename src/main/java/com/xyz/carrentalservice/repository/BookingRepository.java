package com.xyz.carrentalservice.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.xyz.carrentalservice.domain.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

}
