package com.example.smartparking;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bookings")
public class Booking {

	@Id
	@Column(length = 36)
	private String id = UUID.randomUUID().toString();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "slot_id", nullable = false)
	private ParkingSlot slot;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserAccount user;

	@Enumerated(EnumType.STRING)
	@Column(name = "vehicle_type", nullable = false)
	private VehicleType vehicleType;

	@Column(name = "booked_at", nullable = false)
	private Instant bookedAt = Instant.now();

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private BookingStatus status = BookingStatus.ACTIVE;

	@Column(name = "hourly_rate_rupees")
	private Long hourlyRateRupees;

	@Column(name = "total_amount_rupees")
	private Long totalAmountRupees;

	@Enumerated(EnumType.STRING)
	@Column(name = "payment_method")
	private PaymentMethod paymentMethod;

	@Enumerated(EnumType.STRING)
	@Column(name = "payment_status")
	private PaymentStatus paymentStatus;

	protected Booking() {
	}

	public Booking(
			ParkingSlot slot,
			UserAccount user,
			VehicleType vehicleType,
			Instant expiresAt,
			long hourlyRateRupees,
			long totalAmountRupees,
			PaymentMethod paymentMethod,
			PaymentStatus paymentStatus) {
		this.slot = slot;
		this.user = user;
		this.vehicleType = vehicleType;
		this.expiresAt = expiresAt;
		this.hourlyRateRupees = hourlyRateRupees;
		this.totalAmountRupees = totalAmountRupees;
		this.paymentMethod = paymentMethod;
		this.paymentStatus = paymentStatus;
		this.status = BookingStatus.CONFIRMED;
	}

	public String getId() {
		return id;
	}

	public ParkingSlot getSlot() {
		return slot;
	}

	public UserAccount getUser() {
		return user;
	}

	public VehicleType getVehicleType() {
		return vehicleType;
	}

	public Instant getBookedAt() {
		return bookedAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public BookingStatus getStatus() {
		return status;
	}

	public Long getHourlyRateRupees() {
		return hourlyRateRupees;
	}

	public Long getTotalAmountRupees() {
		return totalAmountRupees;
	}

	public PaymentMethod getPaymentMethod() {
		return paymentMethod;
	}

	public PaymentStatus getPaymentStatus() {
		return paymentStatus;
	}

	public void cancel() {
		this.status = BookingStatus.CANCELLED;
	}

	public void expire() {
		this.status = BookingStatus.EXPIRED;
	}
}
