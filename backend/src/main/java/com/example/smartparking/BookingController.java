package com.example.smartparking;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

	private final BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	@PostMapping
	public BookingService.BookingResponse createBooking(
			@Valid @RequestBody CreateBookingRequest request,
			Authentication authentication) {
		return bookingService.createBooking(
				request.slotId(),
				request.durationHours(),
				request.paymentMethod() == null ? PaymentMethod.CASH : request.paymentMethod(),
				currentUser(authentication));
	}

	@GetMapping
	public List<BookingService.BookingResponse> getMyBookings(Authentication authentication) {
		return bookingService.getBookings(currentUser(authentication));
	}

	@DeleteMapping("/{bookingId}")
	public BookingService.BookingResponse cancelBooking(
			@PathVariable String bookingId,
			Authentication authentication) {
		return bookingService.cancelBooking(bookingId, currentUser(authentication));
	}

	private UserAccount currentUser(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserAccount user)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in first");
		}
		return user;
	}

	public record CreateBookingRequest(
			@NotNull Long slotId,
			@Min(1) @Max(24) int durationHours,
			PaymentMethod paymentMethod) {
	}
}
