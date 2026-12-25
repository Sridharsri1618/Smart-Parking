package com.example.smartparking;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SensorHealthService {

	private final ParkingSlotService parkingSlotService;
	private final Duration offlineAfter;

	public SensorHealthService(
			ParkingSlotService parkingSlotService,
			@Value("${app.sensor.offline-after-ms:120000}") long offlineAfterMs) {
		this.parkingSlotService = parkingSlotService;
		this.offlineAfter = Duration.ofMillis(offlineAfterMs);
	}

	@Scheduled(fixedDelayString = "${app.sensor.offline-check-ms:30000}")
	public void markStaleSensorsOffline() {
		parkingSlotService.markStaleSensorsOffline(offlineAfter);
	}
}
