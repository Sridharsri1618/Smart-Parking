package com.example.smartparking;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingGroundRepository extends JpaRepository<ParkingGround, Long> {
	Optional<ParkingGround> findByCode(String code);

	List<ParkingGround> findAllByOrderByNameAsc();
}
