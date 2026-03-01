package com.xyz.carrentalservice.domain.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * CarSegment enum  showing different segments of cars.
 */
public enum CarSegment {
	SMALL, MEDIUM, LARGE, EXTRA_LARGE;

	/**
	 * Json serialization method
	 */
	@JsonValue
	public String getValue() {
		return this.name();
	}

	/**
	 * Method to create a CarSegment enum from a string value, ignoring case
	 * sensitivity. Used during deserialization of Json data.
	 */
	@JsonCreator
	public static CarSegment fromValue(String value) {
		for (CarSegment segment : CarSegment.values()) {
			if (segment.name().equalsIgnoreCase(value)) {
				return segment;
			}
		}
		throw new IllegalArgumentException("Invalid car segment: " + value);
	}
}
