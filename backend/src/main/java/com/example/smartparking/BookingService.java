package com.example.smartparking;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookingService {

	private final BookingRepository bookings;
	private final ParkingSlotRepository slots;
	private final ParkingPricingService pricingService;

	public BookingService(
			BookingRepository bookings,
			ParkingSlotRepository slots,
			ParkingPricingService pricingService) {
		this.bookings = bookings;
		this.slots = slots;
		this.pricingService = pricingService;
	}

	@Transactional
	public BookingResponse createBooking(
			Long slotId,
			int durationHours,
			PaymentMethod paymentMethod,
			UserAccount user) {
		if (durationHours < 1 || durationHours > 24) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking duration must be from 1 to 24 hours");
		}
		if (paymentMethod == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A payment method is required");
		}

		ParkingSlot slot = slots.findByIdForUpdate(slotId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parking slot not found"));
		if (slot.getStatus() != SlotStatus.FREE) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This parking slot is not available");
		}

		ParkingPricingService.PriceQuote quote = pricingService.quote(
				slot.getId(),
				slot.getSlotCode(),
				slot.getVehicleType(),
				durationHours);
		PaymentStatus paymentStatus = paymentMethod == PaymentMethod.GPAY_DEMO
				? PaymentStatus.PAID
				: PaymentStatus.PAY_AT_PARKING;
		slot.reserve();
		Booking booking = bookings.save(new Booking(
				slot,
				user,
				slot.getVehicleType(),
				Instant.now().plus(Duration.ofHours(durationHours)),
				quote.hourlyRateRupees(),
				quote.totalAmountRupees(),
				paymentMethod,
				paymentStatus));
		return BookingResponse.from(booking);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> getBookings(UserAccount user) {
		return bookings.findByUser_IdOrderByBookedAtDesc(user.getId()).stream()
				.map(BookingResponse::from)
				.toList();
	}

	@Transactional
	public BookingResponse cancelBooking(String bookingId, UserAccount user) {
		Booking booking = bookings.findByIdAndUser_Id(bookingId, user.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		return cancel(booking);
	}

	@Transactional
	public BookingResponse cancelBookingAsAdmin(String bookingId) {
		Booking booking = bookings.findById(bookingId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		return cancel(booking);
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> getAllBookings() {
		return bookings.findAllByOrderByBookedAtDesc().stream()
				.map(BookingResponse::from)
				.toList();
	}

	private BookingResponse cancel(Booking booking) {
		if (booking.getStatus() != BookingStatus.ACTIVE
				&& booking.getStatus() != BookingStatus.CONFIRMED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active bookings can be cancelled");
		}
		booking.cancel();
		ParkingSlot slot = booking.getSlot();
		if (slot.getStatus() == SlotStatus.RESERVED) {
			slot.releaseReservation();
		}
		return BookingResponse.from(booking);
	}

	public record CreateBookingRequest(Long slotId, int durationHours, PaymentMethod paymentMethod) {
	}

	public record BookingResponse(
			String id,
			Long slotId,
			String slotCode,
			String groundName,
			String barcodeValue,
			VehicleType vehicleType,
			Instant bookedAt,
			Instant expiresAt,
			BookingStatus status,
			Long hourlyRateRupees,
			Long totalAmountRupees,
			PaymentMethod paymentMethod,
			PaymentStatus paymentStatus,
			String currency) {
		static BookingResponse from(Booking booking) {
			return new BookingResponse(
					booking.getId(),
					booking.getSlot().getId(),
					booking.getSlot().getSlotCode(),
					booking.getSlot().getGround().getName(),
					booking.getSlot().getBarcodeValue(),
					booking.getVehicleType(),
					booking.getBookedAt(),
					booking.getExpiresAt(),
					booking.getStatus(),
					booking.getHourlyRateRupees(),
					booking.getTotalAmountRupees(),
					booking.getPaymentMethod(),
					booking.getPaymentStatus(),
					"INR");
		}
	}
}
