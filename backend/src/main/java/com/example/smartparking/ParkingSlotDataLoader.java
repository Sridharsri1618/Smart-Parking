package com.example.smartparking;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class ParkingSlotDataLoader implements CommandLineRunner {

	private final ParkingSlotRepository parkingSlotRepository;

	public ParkingSlotDataLoader(ParkingSlotRepository parkingSlotRepository) {
		this.parkingSlotRepository = parkingSlotRepository;
	}

	@Override
	public void run(String... args) {
		if (parkingSlotRepository.count() == 0) {
			parkingSlotRepository.saveAll(List.of(
					new ParkingSlot("VEL-01", VehicleType.BIKE, SlotStatus.FREE),
					new ParkingSlot("VEL-02", VehicleType.CAR, SlotStatus.OCCUPIED),
					new ParkingSlot("VEL-03", VehicleType.CAR, SlotStatus.RESERVED),
					new ParkingSlot("VEL-04", VehicleType.TRUCK, SlotStatus.FREE),
					new ParkingSlot("VEL-05", VehicleType.EV, SlotStatus.FREE)));
		}
		List<ParkingSlot> slots = parkingSlotRepository.findAll();
		slots.forEach(ParkingSlot::initializeSensorState);
		parkingSlotRepository.saveAll(slots);
	}
}
