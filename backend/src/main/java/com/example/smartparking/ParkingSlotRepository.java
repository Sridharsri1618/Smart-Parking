package com.example.smartparking;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {
	List<ParkingSlot> findAllByOrderBySlotCodeAsc();

	List<ParkingSlot> findByGroundIsNull();

	long countByGround_Id(Long groundId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select slot from ParkingSlot slot where slot.id = :id")
	Optional<ParkingSlot> findByIdForUpdate(@Param("id") Long id);

	Optional<ParkingSlot> findBySlotCode(String slotCode);

	Optional<ParkingSlot> findByBarcodeValue(String barcodeValue);
}
