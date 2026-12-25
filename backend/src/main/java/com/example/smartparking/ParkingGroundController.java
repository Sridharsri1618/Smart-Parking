package com.example.smartparking;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grounds")
public class ParkingGroundController {

	private final ParkingGroundService parkingGroundService;

	public ParkingGroundController(ParkingGroundService parkingGroundService) {
		this.parkingGroundService = parkingGroundService;
	}

	@GetMapping
	public List<ParkingGroundService.GroundSummary> getGrounds() {
		return parkingGroundService.getGrounds();
	}

	@GetMapping("/nearest")
	public ParkingGroundService.NearestGroundResponse findNearestGround(
			@RequestParam(required = false) String area) {
		return parkingGroundService.findNearestGround(area);
	}
}
