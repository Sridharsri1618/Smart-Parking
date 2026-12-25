package com.example.smartparking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "parking_slots")
public class ParkingSlot {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "slot_code", nullable = false, unique = true)
	private String slotCode;

	@Column(name = "barcode_value", unique = true)
	private String barcodeValue;

	@Enumerated(EnumType.STRING)
	@Column(name = "vehicle_type", nullable = false)
	private VehicleType vehicleType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private SlotStatus status;

	@Enumerated(EnumType.STRING)
	@Column(name = "sensor_status")
	private SensorStatus sensorStatus = SensorStatus.ONLINE;

	@Column(name = "last_sensor_update")
	private Instant lastSensorUpdate = Instant.now();

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ground_id")
	private ParkingGround ground;

	protected ParkingSlot() {
	}

	public ParkingSlot(String slotCode, VehicleType vehicleType, SlotStatus status) {
		this.slotCode = slotCode;
		this.vehicleType = vehicleType;
		this.status = status;
	}

	public ParkingSlot(
			String slotCode,
			VehicleType vehicleType,
			SlotStatus status,
			ParkingGround ground) {
		this(slotCode, vehicleType, status);
		this.ground = ground;
	}

	public Long getId() {
		return id;
	}

	public String getSlotCode() {
		return slotCode;
	}

	public String getBarcodeValue() {
		return barcodeValue;
	}

	public VehicleType getVehicleType() {
		return vehicleType;
	}

	public SlotStatus getStatus() {
		return status;
	}

	public SensorStatus getSensorStatus() {
		return sensorStatus;
	}

	public Instant getLastSensorUpdate() {
		return lastSensorUpdate;
	}

	public ParkingGround getGround() {
		return ground;
	}

	public void assignToGround(ParkingGround ground) {
		this.ground = ground;
	}

	public void initializeBarcodeValue(String barcodeValue) {
		if (this.barcodeValue == null || this.barcodeValue.isBlank()) {
			this.barcodeValue = barcodeValue;
		}
	}

	public void renameLegacyCodeAndBarcode(String slotCode, String barcodeValue) {
		this.slotCode = slotCode;
		this.barcodeValue = barcodeValue;
	}

	public void updateSensorReading(boolean occupied, boolean hasActiveBooking) {
		this.sensorStatus = SensorStatus.ONLINE;
		this.lastSensorUpdate = Instant.now();
		if (occupied) {
			this.status = SlotStatus.OCCUPIED;
		} else {
			this.status = hasActiveBooking ? SlotStatus.RESERVED : SlotStatus.FREE;
		}
	}

	public void reserve() {
		this.status = SlotStatus.RESERVED;
	}

	public void releaseReservation() {
		this.status = SlotStatus.FREE;
	}

	public void initializeSensorState() {
		if (this.sensorStatus == null) {
			this.sensorStatus = SensorStatus.ONLINE;
		}
		if (this.lastSensorUpdate == null) {
			this.lastSensorUpdate = Instant.now();
		}
	}

	public void markSensorOffline() {
		this.sensorStatus = SensorStatus.OFFLINE;
	}
}
