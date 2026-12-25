package com.example.smartparking;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParkingPricingService {

	public long hourlyRateRupees(VehicleType vehicleType) {
		return switch (vehicleType) {
			case BIKE -> 10;
			case CAR -> 30;
			case EV -> 40;
			case TRUCK -> 60;
		};
	}

	public PriceQuote quote(
			Long slotId,
			String slotCode,
			VehicleType vehicleType,
			int durationHours) {
		if (durationHours < 1 || durationHours > 24) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking duration must be from 1 to 24 hours");
		}
		long hourlyRate = hourlyRateRupees(vehicleType);
		return new PriceQuote(
				slotId,
				slotCode,
				vehicleType,
				durationHours,
				hourlyRate,
				Math.multiplyExact(hourlyRate, durationHours),
				"INR");
	}

	public record PriceQuote(
			Long slotId,
			String slotCode,
			VehicleType vehicleType,
			int durationHours,
			long hourlyRateRupees,
			long totalAmountRupees,
			String currency) {
	}
}
