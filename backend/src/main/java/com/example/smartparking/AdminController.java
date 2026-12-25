package com.example.smartparking;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

	private final ParkingSlotService parkingSlotService;
	private final BookingService bookingService;

	public AdminController(ParkingSlotService parkingSlotService, BookingService bookingService) {
		this.parkingSlotService = parkingSlotService;
		this.bookingService = bookingService;
	}

	@GetMapping("/dashboard")
	public DashboardResponse dashboard() {
		List<ParkingSlotService.SlotResponse> slots = parkingSlotService.getSlots(null);
		long occupied = slots.stream().filter(slot -> slot.status() == SlotStatus.OCCUPIED).count();
		long reserved = slots.stream().filter(slot -> slot.status() == SlotStatus.RESERVED).count();
		long offlineSensors = slots.stream()
				.filter(slot -> slot.sensorStatus() == SensorStatus.OFFLINE)
				.count();
		return new DashboardResponse(
				slots.size(),
				occupied,
				reserved,
				slots.size() - occupied - reserved,
				offlineSensors,
				slots,
				bookingService.getAllBookings());
	}

	@PostMapping("/sensors/{slotCode}/reading")
	public ParkingSlotService.SlotResponse simulateSensorReading(
			@PathVariable String slotCode,
			@Valid @RequestBody SensorReadingRequest request) {
		return parkingSlotService.updateSensorReading(slotCode, request.occupied());
	}

	@PostMapping("/bookings/{bookingId}/cancel")
	public BookingService.BookingResponse cancelBooking(@PathVariable String bookingId) {
		return bookingService.cancelBookingAsAdmin(bookingId);
	}

	public record SensorReadingRequest(@NotNull Boolean occupied) {
	}

	public record DashboardResponse(
			long totalSlots,
			long occupiedSlots,
			long reservedSlots,
			long freeSlots,
			long offlineSensors,
			List<ParkingSlotService.SlotResponse> slots,
			List<BookingService.BookingResponse> bookings) {
	}
}
