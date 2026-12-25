package com.example.smartparking;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParkingSlotService {

	private final ParkingSlotRepository slots;
	private final BookingRepository bookings;
	private final ParkingPricingService pricingService;

	public ParkingSlotService(
			ParkingSlotRepository slots,
			BookingRepository bookings,
			ParkingPricingService pricingService) {
		this.slots = slots;
		this.bookings = bookings;
		this.pricingService = pricingService;
	}

	@Transactional(readOnly = true)
	public List<SlotResponse> getSlots(VehicleType vehicleType) {
		return slots.findAllByOrderBySlotCodeAsc().stream()
				.filter(slot -> vehicleType == null || slot.getVehicleType() == vehicleType)
				.map(slot -> SlotResponse.from(
						slot,
						pricingService.hourlyRateRupees(slot.getVehicleType())))
				.toList();
	}

	@Transactional(readOnly = true)
	public ParkingPricingService.PriceQuote getQuote(Long slotId, int durationHours) {
		ParkingSlot slot = slots.findById(slotId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parking slot not found"));
		if (slot.getStatus() != SlotStatus.FREE) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This parking slot is not available");
		}
		return pricingService.quote(slot.getId(), slot.getSlotCode(), slot.getVehicleType(), durationHours);
	}

	@Transactional
	public SlotResponse updateSensorReading(String slotCode, boolean occupied) {
		ParkingSlot slot = slots.findBySlotCode(slotCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parking slot not found"));
		boolean hasActiveBooking = bookings.existsBySlot_IdAndStatusInAndExpiresAtAfter(
				slot.getId(),
				List.of(BookingStatus.ACTIVE, BookingStatus.CONFIRMED),
				Instant.now());
		slot.updateSensorReading(occupied, hasActiveBooking);
		return SlotResponse.from(slot, pricingService.hourlyRateRupees(slot.getVehicleType()));
	}

	@Transactional
	public void markStaleSensorsOffline(Duration offlineAfter) {
		Instant staleBefore = Instant.now().minus(offlineAfter);
		List<ParkingSlot> staleSlots = slots.findAll().stream()
				.filter(slot -> slot.getSensorStatus() == SensorStatus.ONLINE)
				.filter(slot -> slot.getLastSensorUpdate() != null
						&& slot.getLastSensorUpdate().isBefore(staleBefore))
				.toList();
		staleSlots.forEach(ParkingSlot::markSensorOffline);
	}

	public record SlotResponse(
			Long id,
			String slotCode,
			VehicleType vehicleType,
			SlotStatus status,
			SensorStatus sensorStatus,
			java.time.Instant lastSensorUpdate,
			Long groundId,
			String groundName,
			String groundArea,
			String barcodeValue,
			long hourlyRateRupees) {
		static SlotResponse from(ParkingSlot slot, long hourlyRateRupees) {
			return new SlotResponse(
					slot.getId(),
					slot.getSlotCode(),
					slot.getVehicleType(),
					slot.getStatus(),
					slot.getSensorStatus(),
					slot.getLastSensorUpdate(),
					slot.getGround().getId(),
					slot.getGround().getName(),
					slot.getGround().getArea(),
					slot.getBarcodeValue(),
					hourlyRateRupees);
		}
	}
}
