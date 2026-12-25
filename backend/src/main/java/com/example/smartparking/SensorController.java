package com.example.smartparking;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/sensors")
public class SensorController {

	private final ParkingSlotService parkingSlotService;

	public SensorController(ParkingSlotService parkingSlotService) {
		this.parkingSlotService = parkingSlotService;
	}

	@PostMapping("/{slotCode}/reading")
	public ParkingSlotService.SlotResponse receiveReading(
			@PathVariable String slotCode,
			@Valid @RequestBody SensorReadingRequest request) {
		return parkingSlotService.updateSensorReading(slotCode, request.occupied());
	}

	public record SensorReadingRequest(@NotNull Boolean occupied) {
	}
}
