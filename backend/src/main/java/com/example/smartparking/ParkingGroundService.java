package com.example.smartparking;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParkingGroundService {

	private static final double EARTH_RADIUS_KM = 6371.0;
	private static final Map<String, AreaPoint> CHENNAI_AREAS = Map.ofEntries(
			Map.entry("velachery", new AreaPoint("Velachery", 12.9755, 80.2207)),
			Map.entry("adyar", new AreaPoint("Adyar", 13.0067, 80.2575)),
			Map.entry("tnagar", new AreaPoint("T. Nagar", 13.0418, 80.2341)),
			Map.entry("annanagar", new AreaPoint("Anna Nagar", 13.0850, 80.2101)),
			Map.entry("guindy", new AreaPoint("Guindy", 13.0067, 80.2206)),
			Map.entry("tambaram", new AreaPoint("Tambaram", 12.9249, 80.1000)),
			Map.entry("mylapore", new AreaPoint("Mylapore", 13.0368, 80.2676)),
			Map.entry("porur", new AreaPoint("Porur", 13.0382, 80.1565)),
			Map.entry("egmore", new AreaPoint("Egmore", 13.0732, 80.2609)),
			Map.entry("thoraipakkam", new AreaPoint("Thoraipakkam", 12.9416, 80.2362)),
			Map.entry("taramani", new AreaPoint("Taramani", 12.9787, 80.2414)),
			Map.entry("perungudi", new AreaPoint("Perungudi", 12.9600, 80.2450)),
			Map.entry("thiruvanmiyur", new AreaPoint("Thiruvanmiyur", 12.9830, 80.2590)),
			Map.entry("besantnagar", new AreaPoint("Besant Nagar", 13.0000, 80.2690)),
			Map.entry("pallikaranai", new AreaPoint("Pallikaranai", 12.9370, 80.2150)),
			Map.entry("chromepet", new AreaPoint("Chromepet", 12.9510, 80.1460)),
			Map.entry("pallavaram", new AreaPoint("Pallavaram", 12.9670, 80.1500)),
			Map.entry("saidapet", new AreaPoint("Saidapet", 13.0210, 80.2240)),
			Map.entry("nungambakkam", new AreaPoint("Nungambakkam", 13.0560, 80.2420)),
			Map.entry("sholinganallur", new AreaPoint("Sholinganallur", 12.9000, 80.2270)));

	private final ParkingGroundRepository grounds;
	private final ParkingSlotRepository slots;

	public ParkingGroundService(ParkingGroundRepository grounds, ParkingSlotRepository slots) {
		this.grounds = grounds;
		this.slots = slots;
	}

	@Transactional(readOnly = true)
	public List<GroundSummary> getGrounds() {
		return grounds.findAllByOrderByNameAsc().stream()
				.map(this::toSummary)
				.toList();
	}

	@Transactional(readOnly = true)
	public NearestGroundResponse findNearestGround(String area) {
		AreaPoint requestedPoint = CHENNAI_AREAS.get(normalize(area));
		boolean usedDefaultArea = requestedPoint == null;
		AreaPoint searchPoint = usedDefaultArea
				? CHENNAI_AREAS.get("velachery")
				: requestedPoint;

		ParkingGround nearest = grounds.findAllByOrderByNameAsc().stream()
				.min(Comparator.comparingDouble(ground -> distanceKm(
						searchPoint.latitude(),
						searchPoint.longitude(),
						ground.getLatitude(),
						ground.getLongitude())))
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.SERVICE_UNAVAILABLE,
						"No parking grounds are configured"));

		String message = usedDefaultArea
				? defaultAreaMessage(area)
				: "Nearest ground to " + searchPoint.name() + " is " + nearest.getArea() + ".";
		return new NearestGroundResponse(
				toSummary(nearest),
				roundToOneDecimal(distanceKm(
						searchPoint.latitude(),
						searchPoint.longitude(),
						nearest.getLatitude(),
						nearest.getLongitude())),
				area,
				usedDefaultArea,
				message);
	}

	private GroundSummary toSummary(ParkingGround ground) {
		String directionsUrl = "https://www.google.com/maps/dir/?api=1&destination="
				+ ground.getLatitude() + "," + ground.getLongitude();
		return new GroundSummary(
				ground.getId(),
				ground.getCode(),
				ground.getName(),
				ground.getArea(),
				ground.getLatitude(),
				ground.getLongitude(),
				directionsUrl,
				slots.countByGround_Id(ground.getId()));
	}

	private String normalize(String area) {
		return area == null
				? ""
				: area.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	private String defaultAreaMessage(String area) {
		return area == null || area.isBlank()
				? "No area entered. Showing Velachery as the default."
				: "Area not recognized. Showing Velachery as the default.";
	}

	private double distanceKm(double latitude1, double longitude1, double latitude2, double longitude2) {
		double latDistance = Math.toRadians(latitude2 - latitude1);
		double lonDistance = Math.toRadians(longitude2 - longitude1);
		double startLatitude = Math.toRadians(latitude1);
		double endLatitude = Math.toRadians(latitude2);
		double haversine = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
				+ Math.cos(startLatitude) * Math.cos(endLatitude)
				* Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
		return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(haversine), Math.sqrt(1 - haversine));
	}

	private double roundToOneDecimal(double value) {
		return Math.round(value * 10.0) / 10.0;
	}

	public record GroundSummary(
			Long id,
			String code,
			String name,
			String area,
			double latitude,
			double longitude,
			String directionsUrl,
			long slotCount) {
	}

	public record NearestGroundResponse(
			GroundSummary ground,
			double distanceKm,
			String requestedArea,
			boolean usedDefaultArea,
			String message) {
	}

	private record AreaPoint(String name, double latitude, double longitude) {
	}
}
