package com.example.smartparking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "parking_grounds")
public class ParkingGround {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "ground_code", nullable = false, unique = true)
	private String code;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private String area;

	@Column(name = "slot_code_prefix", nullable = false, unique = true)
	private String slotCodePrefix;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	protected ParkingGround() {
	}

	public ParkingGround(
			String code,
			String name,
			String area,
			String slotCodePrefix,
			double latitude,
			double longitude) {
		this.code = code;
		this.name = name;
		this.area = area;
		this.slotCodePrefix = slotCodePrefix;
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public String getArea() {
		return area;
	}

	public String getSlotCodePrefix() {
		return slotCodePrefix;
	}

	public double getLatitude() {
		return latitude;
	}

	public double getLongitude() {
		return longitude;
	}
}
