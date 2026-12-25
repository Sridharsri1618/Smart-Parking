package com.example.smartparking;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ParkingSlotController {

	private final ParkingSlotService parkingSlotService;
	private final String mapUrl;

	public ParkingSlotController(
			ParkingSlotService parkingSlotService,
			@Value("${app.parking-lot.map-url}") String mapUrl) {
		this.parkingSlotService = parkingSlotService;
		this.mapUrl = mapUrl;
	}

	@GetMapping("/slots")
	public List<ParkingSlotService.SlotResponse> getSlots(
			@RequestParam(required = false) VehicleType vehicleType) {
		return parkingSlotService.getSlots(vehicleType);
	}

	@GetMapping("/slots/{slotId}/quote")
	public ParkingPricingService.PriceQuote getPriceQuote(
			@PathVariable Long slotId,
			@RequestParam int durationHours) {
		return parkingSlotService.getQuote(slotId, durationHours);
	}

	@GetMapping("/parking-lot")
	public ParkingLotResponse getParkingLot() {
		return new ParkingLotResponse(mapUrl);
	}

	public record ParkingLotResponse(String directionsUrl) {
	}
}
