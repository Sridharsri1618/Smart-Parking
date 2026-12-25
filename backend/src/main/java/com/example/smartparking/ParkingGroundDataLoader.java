package com.example.smartparking;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(2)
public class ParkingGroundDataLoader implements CommandLineRunner {

	private static final List<GroundSeed> GROUNDS = List.of(
			new GroundSeed("VELACHERY", "Velachery Parking Ground", "Velachery", "VEL", 12.9755, 80.2207),
			new GroundSeed("ADYAR", "Adyar Parking Ground", "Adyar", "ADY", 13.0067, 80.2575),
			new GroundSeed("T_NAGAR", "T. Nagar Parking Ground", "T. Nagar", "TNG", 13.0418, 80.2341),
			new GroundSeed("ANNA_NAGAR", "Anna Nagar Parking Ground", "Anna Nagar", "ANN", 13.0850, 80.2101),
			new GroundSeed("GUINDY", "Guindy Parking Ground", "Guindy", "GND", 13.0067, 80.2206),
			new GroundSeed("TAMBARAM", "Tambaram Parking Ground", "Tambaram", "TAM", 12.9249, 80.1000),
			new GroundSeed("MYLAPORE", "Mylapore Parking Ground", "Mylapore", "MYL", 13.0368, 80.2676),
			new GroundSeed("PORUR", "Porur Parking Ground", "Porur", "POR", 13.0382, 80.1565),
			new GroundSeed("EGMORE", "Egmore Parking Ground", "Egmore", "EGM", 13.0732, 80.2609),
			new GroundSeed("THORAIPAKKAM", "Thoraipakkam Parking Ground", "Thoraipakkam", "THO", 12.9416, 80.2362));

	private static final VehicleType[] VEHICLE_TYPES = {
			VehicleType.BIKE, VehicleType.CAR, VehicleType.EV, VehicleType.TRUCK
	};
	private static final SlotStatus[] SLOT_STATUSES = {
			SlotStatus.FREE, SlotStatus.OCCUPIED, SlotStatus.RESERVED
	};

	private final ParkingGroundRepository grounds;
	private final ParkingSlotRepository slots;
	private final BookingRepository bookings;
	private final JdbcTemplate jdbcTemplate;

	public ParkingGroundDataLoader(
			ParkingGroundRepository grounds,
			ParkingSlotRepository slots,
			BookingRepository bookings,
			JdbcTemplate jdbcTemplate) {
		this.grounds = grounds;
		this.slots = slots;
		this.bookings = bookings;
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	@Transactional
	public void run(String... args) {
		bookings.deleteByStatus(BookingStatus.CANCELLED);

		List<ParkingGround> savedGrounds = new ArrayList<>();
		for (GroundSeed seed : GROUNDS) {
			ParkingGround ground = grounds.findByCode(seed.code())
					.orElseGet(() -> grounds.save(new ParkingGround(
							seed.code(),
							seed.name(),
							seed.area(),
							seed.slotCodePrefix(),
							seed.latitude(),
							seed.longitude())));
			savedGrounds.add(ground);
		}

		ParkingGround velachery = savedGrounds.get(0);
		List<ParkingSlot> unassignedSlots = slots.findByGroundIsNull();
		unassignedSlots.forEach(slot -> slot.assignToGround(velachery));
		slots.saveAll(unassignedSlots);
		renameLegacyVelacherySlots();

		for (int groundIndex = 0; groundIndex < GROUNDS.size(); groundIndex++) {
			GroundSeed seed = GROUNDS.get(groundIndex);
			ParkingGround ground = savedGrounds.get(groundIndex);
			long existingCount = slots.countByGround_Id(ground.getId());
			int nextSlotNumber = (int) existingCount + 1;
			while (existingCount < 10) {
				String slotCode = nextSlotCode(seed.slotCodePrefix(), nextSlotNumber);
				while (slots.findBySlotCode(slotCode).isPresent()) {
					nextSlotNumber++;
					slotCode = nextSlotCode(seed.slotCodePrefix(), nextSlotNumber);
				}
				int patternIndex = (nextSlotNumber - 1) % VEHICLE_TYPES.length;
				slots.save(new ParkingSlot(
						slotCode,
						VEHICLE_TYPES[patternIndex],
						SLOT_STATUSES[(nextSlotNumber - 1) % SLOT_STATUSES.length],
						ground));
				existingCount++;
				nextSlotNumber++;
			}
		}

		List<ParkingSlot> allSlots = slots.findAll();
		allSlots.forEach(slot -> slot.initializeBarcodeValue(barcodeValue(slot)));
		slots.saveAll(allSlots);
	}

	private void renameLegacyVelacherySlots() {
		for (int number = 1; number <= 5; number++) {
			String legacyCode = "A-" + String.format(Locale.ROOT, "%02d", number);
			String newCode = nextSlotCode("VEL", number);
			ParkingSlot legacySlot = slots.findBySlotCode(legacyCode).orElse(null);
			if (legacySlot == null) {
				continue;
			}

			ensureNoCodeCollision(newCode, legacySlot);
			ensureNoBarcodeCollision(newCode, legacySlot);
			int updatedRows = jdbcTemplate.update(
					"UPDATE parking_slots SET slot_code = ?, barcode_value = ? WHERE id = ?",
					newCode,
					newCode,
					legacySlot.getId());
			if (updatedRows != 1) {
				throw new IllegalStateException(
						"Expected to rename exactly one parking slot with code " + legacyCode
								+ ", but updated " + updatedRows + " rows.");
			}
			legacySlot.renameLegacyCodeAndBarcode(newCode, newCode);
		}
	}

	private void ensureNoCodeCollision(String newCode, ParkingSlot legacySlot) {
		slots.findBySlotCode(newCode)
				.filter(existing -> !existing.getId().equals(legacySlot.getId()))
				.ifPresent(existing -> {
					throw new IllegalStateException(
							"Cannot rename " + legacySlot.getSlotCode()
									+ " to " + newCode + ": that slot code is already in use.");
				});
	}

	private void ensureNoBarcodeCollision(String newBarcode, ParkingSlot legacySlot) {
		slots.findByBarcodeValue(newBarcode)
				.filter(existing -> !existing.getId().equals(legacySlot.getId()))
				.ifPresent(existing -> {
					throw new IllegalStateException(
							"Cannot assign barcode " + newBarcode
									+ ": that barcode is already in use.");
				});
	}

	private String barcodeValue(ParkingSlot slot) {
		String prefix = slot.getGround().getSlotCodePrefix();
		String slotCode = slot.getSlotCode();
		if (slotCode.startsWith(prefix + "-")) {
			slotCode = slotCode.substring(prefix.length() + 1);
		}
		return prefix + "-" + slotCode.replace("-", "");
	}

	private String nextSlotCode(String prefix, int slotNumber) {
		return prefix + "-" + String.format(Locale.ROOT, "%02d", slotNumber);
	}

	private record GroundSeed(
			String code,
			String name,
			String area,
			String slotCodePrefix,
			double latitude,
			double longitude) {
	}
}
