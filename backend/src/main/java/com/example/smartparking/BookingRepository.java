package com.example.smartparking;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, String> {
	List<Booking> findByUser_IdOrderByBookedAtDesc(Long userId);

	List<Booking> findAllByOrderByBookedAtDesc();

	Optional<Booking> findByIdAndUser_Id(String id, Long userId);

	List<Booking> findByStatusInAndExpiresAtLessThanEqual(
			List<BookingStatus> statuses,
			Instant now);

	boolean existsBySlot_IdAndStatusInAndExpiresAtAfter(
			Long slotId,
			List<BookingStatus> statuses,
			Instant now);

	int deleteByStatus(BookingStatus status);
}
