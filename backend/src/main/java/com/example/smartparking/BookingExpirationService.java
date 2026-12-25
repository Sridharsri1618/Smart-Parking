package com.example.smartparking;

import java.time.Instant;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BookingExpirationService {

	private final BookingRepository bookings;

	public BookingExpirationService(BookingRepository bookings) {
		this.bookings = bookings;
	}

	@Scheduled(fixedDelayString = "${app.booking.expiry-check-ms:60000}")
	@Transactional
	public void expirePastBookings() {
		for (Booking booking : bookings.findByStatusInAndExpiresAtLessThanEqual(
				List.of(BookingStatus.ACTIVE, BookingStatus.CONFIRMED),
				Instant.now())) {
			booking.expire();
			if (booking.getSlot().getStatus() == SlotStatus.RESERVED) {
				booking.getSlot().releaseReservation();
			}
		}
	}
}
