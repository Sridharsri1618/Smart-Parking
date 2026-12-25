package com.example.smartparking;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;

@SpringBootTest
@AutoConfigureMockMvc
class SmartParkingSystemApplicationTests {

	@Autowired
	private ParkingSlotRepository parkingSlotRepository;

	@Autowired
	private ParkingGroundRepository parkingGroundRepository;

	@Autowired
	private ParkingGroundDataLoader parkingGroundDataLoader;

	@Autowired
	private BookingStatusSchemaMigration bookingStatusSchemaMigration;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private BookingService bookingService;

	@Autowired
	private ParkingSlotService parkingSlotService;

	@Autowired
	private ParkingPricingService pricingService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Test
	@Transactional
	void createsTenGroundsAndPreservesExistingSampleSlots() {
		parkingGroundDataLoader.run();

		assertEquals(10, parkingGroundRepository.count());
		assertEquals(100, parkingSlotRepository.count());
		for (ParkingGround ground : parkingGroundRepository.findAll()) {
			assertEquals(10, parkingSlotRepository.countByGround_Id(ground.getId()));
		}
		List<ParkingSlot> allSlots = parkingSlotRepository.findAll();
		assertEquals(100, allSlots.stream().map(ParkingSlot::getBarcodeValue).distinct().count());
		assertFalse(allSlots.stream().anyMatch(slot -> slot.getBarcodeValue() == null));
		for (int number = 1; number <= 10; number++) {
			assertTrue(parkingSlotRepository.findBySlotCode(
					"VEL-" + String.format(java.util.Locale.ROOT, "%02d", number)).isPresent());
		}
		for (int number = 1; number <= 5; number++) {
			assertTrue(parkingSlotRepository.findBySlotCode(
					"A-" + String.format(java.util.Locale.ROOT, "%02d", number)).isEmpty());
		}

		ParkingSlot existingSlot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		assertEquals(SlotStatus.FREE, existingSlot.getStatus());
		assertEquals("Velachery", existingSlot.getGround().getArea());
		assertEquals("VEL-01", existingSlot.getBarcodeValue());
	}

	@Test
	@Transactional
	void startupRenamesLegacySlotCodesWithoutReplacingExistingBookings() {
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		UserAccount user = userAccountRepository.save(new UserAccount(
				"rename-" + UUID.randomUUID() + "@example.com",
				passwordEncoder.encode(UUID.randomUUID().toString()),
				UserRole.USER));
		BookingService.BookingResponse booking = bookingService.createBooking(
				slot.getId(), 1, PaymentMethod.CASH, user);
		entityManager.flush();
		for (int number = 1; number <= 5; number++) {
			String slotNumber = String.format(java.util.Locale.ROOT, "%02d", number);
			ParkingSlot legacySlot = parkingSlotRepository.findBySlotCode("VEL-" + slotNumber).orElseThrow();
			jdbcTemplate.update(
					"UPDATE parking_slots SET slot_code = ?, barcode_value = ? WHERE id = ?",
					"A-" + slotNumber,
					"VEL-A" + slotNumber,
					legacySlot.getId());
		}
		entityManager.clear();

		parkingGroundDataLoader.run();

		ParkingSlot renamedSlot = parkingSlotRepository.findById(slot.getId()).orElseThrow();
		BookingService.BookingResponse existingBooking = bookingService.getBookings(user).get(0);
		for (int number = 1; number <= 5; number++) {
			String slotNumber = String.format(java.util.Locale.ROOT, "%02d", number);
			ParkingSlot migratedSlot = parkingSlotRepository.findBySlotCode("VEL-" + slotNumber).orElseThrow();
			assertEquals("VEL-" + slotNumber, migratedSlot.getBarcodeValue());
		}
		assertEquals("VEL-01", renamedSlot.getSlotCode());
		assertEquals("VEL-01", renamedSlot.getBarcodeValue());
		assertEquals(BookingStatus.CONFIRMED, bookingRepository.findById(booking.id()).orElseThrow().getStatus());
		assertEquals("VEL-01", existingBooking.slotCode());
		assertEquals("VEL-01", existingBooking.barcodeValue());
		assertEquals(100, parkingSlotRepository.count());
	}

	@Test
	@Transactional
	void startupBackfillsMissingBarcodesWithoutResettingExistingSlots() {
		jdbcTemplate.update(
				"UPDATE parking_slots SET barcode_value = NULL WHERE slot_code = ?",
				"VEL-01");

		parkingGroundDataLoader.run();

		List<ParkingSlot> allSlots = parkingSlotRepository.findAll();
		assertEquals(100, allSlots.size());
		assertEquals(100, allSlots.stream().map(ParkingSlot::getBarcodeValue).distinct().count());
		assertFalse(allSlots.stream().anyMatch(slot -> slot.getBarcodeValue() == null));
		ParkingSlot existingSlot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		assertEquals("VEL-01", existingSlot.getBarcodeValue());
		assertEquals(SlotStatus.FREE, existingSlot.getStatus());
	}

	@Test
	void servesTheFrontendAndOpenApiDocumentation() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(forwardedUrl("index.html"));
		mockMvc.perform(get("/index.html"))
				.andExpect(status().isOk())
				.andExpect(result -> {
					String page = result.getResponse().getContentAsString();
					assertTrue(page.contains("Spideyy Parking"));
					assertTrue(page.contains("id=\"login-page\""));
					assertTrue(page.contains("id=\"about-page\""));
					assertTrue(page.contains("id=\"admin-page\""));
				});
		mockMvc.perform(get("/code128.js"))
				.andExpect(status().isOk())
				.andExpect(result -> assertTrue(
						result.getResponse().getContentAsString().contains("createCode128Svg")));
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Smart Parking API"));
	}

	@Test
	void signedOutVisitorsCanLoadGroundsSlotsAndDirections() throws Exception {
		mockMvc.perform(get("/api/slots"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(100))
				.andExpect(jsonPath("$[0].barcodeValue").isNotEmpty());
		mockMvc.perform(get("/api/parking-lot"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.directionsUrl").isNotEmpty());
		mockMvc.perform(get("/api/grounds"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(10));
	}

	@Test
	void serverPricingUsesTheConfiguredRupeeRates() {
		assertEquals(10, pricingService.hourlyRateRupees(VehicleType.BIKE));
		assertEquals(30, pricingService.hourlyRateRupees(VehicleType.CAR));
		assertEquals(40, pricingService.hourlyRateRupees(VehicleType.EV));
		assertEquals(60, pricingService.hourlyRateRupees(VehicleType.TRUCK));
	}

	@Test
	@Transactional
	void priceQuoteDoesNotCreateABookingOrReserveTheSlot() {
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		long bookingCount = bookingRepository.count();

		ParkingPricingService.PriceQuote quote = parkingSlotService.getQuote(slot.getId(), 3);

		assertEquals(10, quote.hourlyRateRupees());
		assertEquals(30, quote.totalAmountRupees());
		assertEquals("INR", quote.currency());
		assertEquals(SlotStatus.FREE, slot.getStatus());
		assertEquals(bookingCount, bookingRepository.count());
	}

	@Test
	void anonymousQuoteApiReturnsServerCalculatedRupees() throws Exception {
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		mockMvc.perform(get("/api/slots/{slotId}/quote", slot.getId()).param("durationHours", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.hourlyRateRupees").value(10))
				.andExpect(jsonPath("$.totalAmountRupees").value(20))
				.andExpect(jsonPath("$.currency").value("INR"));
	}

	@Test
	void nearestGroundUsesApproximateAreaCoordinatesAndDefaultsUnknownAreas() throws Exception {
		mockMvc.perform(get("/api/grounds/nearest").param("area", "Taramani"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.usedDefaultArea").value(false))
				.andExpect(jsonPath("$.ground.area").value("Velachery"))
				.andExpect(jsonPath("$.ground.directionsUrl").isNotEmpty());
		mockMvc.perform(get("/api/grounds/nearest").param("area", "Unknown place"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.usedDefaultArea").value(true))
				.andExpect(jsonPath("$.ground.area").value("Velachery"))
				.andExpect(jsonPath("$.message").value("Area not recognized. Showing Velachery as the default."));
	}

	@Test
	@Transactional
	void configuredAdminPasswordCanBeRotatedAndUsedToSignIn() throws Exception {
		String email = "admin-" + UUID.randomUUID() + "@example.com";
		String firstPassword = UUID.randomUUID().toString();
		String currentPassword = UUID.randomUUID().toString();

		new AdminAccountLoader(userAccountRepository, passwordEncoder, email, firstPassword).run();
		new AdminAccountLoader(userAccountRepository, passwordEncoder, email, currentPassword).run();

		UserAccount admin = userAccountRepository.findByEmail(email).orElseThrow();
		assertEquals(UserRole.ADMIN, admin.getRole());
		assertTrue(passwordEncoder.matches(currentPassword, admin.getPassword()));
		assertFalse(passwordEncoder.matches(firstPassword, admin.getPassword()));

		CsrfData csrf = getCsrfData();
		mockMvc.perform(post("/api/auth/login")
						.cookie(csrf.cookie())
						.header("X-XSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + currentPassword + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("ADMIN"));
	}

	@Test
	void invalidLoginReturnsSameClearMessageForUnknownEmailOrPassword() throws Exception {
		CsrfData csrf = getCsrfData();
		String existingEmail = "known-" + UUID.randomUUID() + "@example.com";
		userAccountRepository.save(new UserAccount(
				existingEmail,
				passwordEncoder.encode(UUID.randomUUID().toString()),
				UserRole.USER));

		mockMvc.perform(post("/api/auth/login")
						.cookie(csrf.cookie())
						.header("X-XSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"nobody@example.com\",\"password\":\""
								+ UUID.randomUUID() + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Email or password is incorrect."));

		mockMvc.perform(post("/api/auth/login")
						.cookie(csrf.cookie())
						.header("X-XSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + existingEmail + "\",\"password\":\""
								+ UUID.randomUUID() + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Email or password is incorrect."));
	}

	@Test
	@Transactional
	void aParkingSlotCannotBeBookedTwice() {
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		UserAccount user = userAccountRepository.save(new UserAccount(
				"booking-" + UUID.randomUUID() + "@example.com",
				passwordEncoder.encode(UUID.randomUUID().toString()),
				UserRole.USER));

		BookingService.BookingResponse booking = bookingService.createBooking(
				slot.getId(),
				2,
				PaymentMethod.GPAY_DEMO,
				user);
		assertNotNull(booking.id());
		assertEquals(BookingStatus.CONFIRMED, booking.status());
		assertEquals("Velachery Parking Ground", booking.groundName());
		assertEquals("VEL-01", booking.barcodeValue());
		assertEquals(PaymentStatus.PAID, booking.paymentStatus());
		assertEquals(10, booking.hourlyRateRupees());
		assertEquals(20, booking.totalAmountRupees());
		assertEquals(SlotStatus.RESERVED, slot.getStatus());
		BookingService.BookingResponse history = bookingService.getBookings(user).get(0);
		assertEquals(PaymentMethod.GPAY_DEMO, history.paymentMethod());
		assertEquals(PaymentStatus.PAID, history.paymentStatus());
		assertEquals(20, history.totalAmountRupees());
		assertEquals(PaymentStatus.PAID, bookingService.getAllBookings().get(0).paymentStatus());

		org.springframework.web.server.ResponseStatusException error = assertThrows(
				org.springframework.web.server.ResponseStatusException.class,
				() -> bookingService.createBooking(slot.getId(), 2, PaymentMethod.GPAY_DEMO, user));
		assertEquals(409, error.getStatusCode().value());
	}

	@Test
	void bookingApiReturnsGroundAndBarcodeInBookingAndHistoryResponses() throws Exception {
		String email = "barcode-api-" + UUID.randomUUID() + "@example.com";
		String password = UUID.randomUUID().toString();
		userAccountRepository.save(new UserAccount(
				email,
				passwordEncoder.encode(password),
				UserRole.USER));
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		try {
			CsrfData csrf = getCsrfData();
			MvcResult login = mockMvc.perform(post("/api/auth/login")
							.cookie(csrf.cookie())
							.header("X-XSRF-TOKEN", csrf.token())
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
					.andExpect(status().isOk())
					.andReturn();
			MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
			assertNotNull(session);

			mockMvc.perform(post("/api/bookings")
							.session(session)
							.cookie(csrf.cookie())
							.header("X-XSRF-TOKEN", csrf.token())
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"slotId\":" + slot.getId()
									+ ",\"durationHours\":2,\"paymentMethod\":\"GPAY_DEMO\"}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.groundName").value("Velachery Parking Ground"))
					.andExpect(jsonPath("$.barcodeValue").value("VEL-01"))
					.andExpect(jsonPath("$.currency").value("INR"));

			mockMvc.perform(get("/api/bookings").session(session))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[0].groundName").value("Velachery Parking Ground"))
					.andExpect(jsonPath("$[0].barcodeValue").value("VEL-01"));
		} finally {
			UserAccount user = userAccountRepository.findByEmail(email).orElseThrow();
			bookingRepository.findByUser_IdOrderByBookedAtDesc(user.getId())
					.forEach(booking -> bookingRepository.deleteById(booking.getId()));
			ParkingSlot slotToRelease = parkingSlotRepository.findById(slot.getId()).orElseThrow();
			slotToRelease.releaseReservation();
			parkingSlotRepository.save(slotToRelease);
			userAccountRepository.delete(user);
		}
	}

	@Test
	@Transactional
	void cashBookingConfirmsAndSavesServerCalculatedAmount() {
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("ADY-04").orElseThrow();
		UserAccount user = userAccountRepository.save(new UserAccount(
				"cash-" + UUID.randomUUID() + "@example.com",
				passwordEncoder.encode(UUID.randomUUID().toString()),
				UserRole.USER));

		BookingService.BookingResponse booking = bookingService.createBooking(
				slot.getId(),
				3,
				PaymentMethod.CASH,
				user);

		assertEquals(BookingStatus.CONFIRMED, booking.status());
		assertEquals(PaymentMethod.CASH, booking.paymentMethod());
		assertEquals(PaymentStatus.PAY_AT_PARKING, booking.paymentStatus());
		assertEquals(60, booking.hourlyRateRupees());
		assertEquals(180, booking.totalAmountRupees());
	}

	@Test
	void widensLegacyBookingStatusColumnWithoutLosingExistingBookings() {
		String email = "status-migration-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userAccountRepository.save(new UserAccount(
				email,
				passwordEncoder.encode(UUID.randomUUID().toString()),
				UserRole.USER));
		ParkingSlot slot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		BookingService.BookingResponse booking = bookingService.createBooking(
				slot.getId(),
				1,
				PaymentMethod.CASH,
				user);

		try {
			jdbcTemplate.update(
					"UPDATE bookings SET status = ? WHERE id = ?",
					"ACTIVE",
					booking.id());
			jdbcTemplate.execute("ALTER TABLE bookings ALTER COLUMN status VARCHAR(8) NOT NULL");

			bookingStatusSchemaMigration.run();

			assertEquals(
					"ACTIVE",
					jdbcTemplate.queryForObject(
							"SELECT status FROM bookings WHERE id = ?",
							String.class,
							booking.id()));
			assertEquals(
					10L,
					jdbcTemplate.queryForObject(
							"SELECT total_amount_rupees FROM bookings WHERE id = ?",
							Long.class,
							booking.id()));
			jdbcTemplate.update(
					"UPDATE bookings SET status = ? WHERE id = ?",
					"CONFIRMED",
					booking.id());
			assertEquals(
					"CONFIRMED",
					jdbcTemplate.queryForObject(
							"SELECT status FROM bookings WHERE id = ?",
							String.class,
							booking.id()));
		} finally {
			bookingRepository.deleteById(booking.id());
			ParkingSlot slotToRelease = parkingSlotRepository.findById(slot.getId()).orElseThrow();
			slotToRelease.releaseReservation();
			parkingSlotRepository.save(slotToRelease);
			userAccountRepository.delete(user);
		}
	}

	@Test
	void startupCleanupDeletesAllCancelledBookingsAndPreservesConfirmedBookings() {
		String email = "cleanup-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userAccountRepository.save(new UserAccount(
				email,
				passwordEncoder.encode(UUID.randomUUID().toString()),
				UserRole.USER));
		ParkingSlot legacySlot = parkingSlotRepository.findBySlotCode("VEL-01").orElseThrow();
		ParkingSlot validSlot = parkingSlotRepository.findBySlotCode("VEL-04").orElseThrow();
		ParkingSlot activeSlot = parkingSlotRepository.findBySlotCode("ADY-01").orElseThrow();
		BookingService.BookingResponse legacyBooking = bookingService.createBooking(
				legacySlot.getId(), 1, PaymentMethod.CASH, user);
		BookingService.BookingResponse validCancelledBooking = bookingService.createBooking(
				validSlot.getId(), 1, PaymentMethod.CASH, user);
		BookingService.BookingResponse activeLegacyBooking = bookingService.createBooking(
				activeSlot.getId(), 1, PaymentMethod.CASH, user);

		try {
			bookingService.cancelBooking(legacyBooking.id(), user);
			bookingService.cancelBooking(validCancelledBooking.id(), user);
			jdbcTemplate.update(
					"UPDATE bookings SET hourly_rate_rupees = NULL, total_amount_rupees = NULL, "
							+ "payment_method = NULL, payment_status = NULL WHERE id = ?",
					legacyBooking.id());
			jdbcTemplate.update(
							"UPDATE bookings SET hourly_rate_rupees = NULL, total_amount_rupees = NULL, "
									+ "payment_method = NULL, payment_status = NULL WHERE id = ?",
							activeLegacyBooking.id());

			parkingGroundDataLoader.run();

			assertFalse(bookingRepository.existsById(legacyBooking.id()));
			assertFalse(bookingRepository.existsById(validCancelledBooking.id()));
			assertTrue(bookingRepository.existsById(activeLegacyBooking.id()));
		} finally {
			if (bookingRepository.existsById(legacyBooking.id())) {
				bookingRepository.deleteById(legacyBooking.id());
			}
			if (bookingRepository.existsById(validCancelledBooking.id())) {
				bookingRepository.deleteById(validCancelledBooking.id());
			}
			bookingRepository.deleteById(activeLegacyBooking.id());
			ParkingSlot legacySlotToRelease = parkingSlotRepository.findById(legacySlot.getId()).orElseThrow();
			legacySlotToRelease.releaseReservation();
			parkingSlotRepository.save(legacySlotToRelease);
			ParkingSlot validSlotToRelease = parkingSlotRepository.findById(validSlot.getId()).orElseThrow();
			validSlotToRelease.releaseReservation();
			parkingSlotRepository.save(validSlotToRelease);
			ParkingSlot activeSlotToRelease = parkingSlotRepository.findById(activeSlot.getId()).orElseThrow();
			activeSlotToRelease.releaseReservation();
			parkingSlotRepository.save(activeSlotToRelease);
			userAccountRepository.delete(user);
		}
	}

	@Test
	void passwordsAreHashedAndRegularUsersCannotOpenTheAdminDashboard() throws Exception {
		String email = "security-" + UUID.randomUUID() + "@example.com";
		String rawPassword = UUID.randomUUID().toString();
		CsrfData csrf = getCsrfData();

		mockMvc.perform(post("/api/auth/register")
						.cookie(csrf.cookie())
						.header("X-XSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + rawPassword + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("USER"));

		UserAccount savedUser = userAccountRepository.findByEmail(email).orElseThrow();
		assertNotEquals(rawPassword, savedUser.getPassword());
		assertTrue(passwordEncoder.matches(rawPassword, savedUser.getPassword()));

		MvcResult login = mockMvc.perform(post("/api/auth/login")
						.cookie(csrf.cookie())
						.header("X-XSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + rawPassword + "\"}"))
				.andExpect(status().isOk())
				.andReturn();
		MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
		assertNotNull(session);

		mockMvc.perform(get("/api/admin/dashboard").session(session))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email));
	}

	private CsrfData getCsrfData() throws Exception {
		MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
		assertNotNull(cookie);
		java.util.regex.Matcher token = java.util.regex.Pattern
				.compile("\"token\":\"([^\"]+)\"")
				.matcher(result.getResponse().getContentAsString());
		org.junit.jupiter.api.Assertions.assertTrue(token.find());
		return new CsrfData(cookie, token.group(1));
	}

	private record CsrfData(Cookie cookie, String token) {
	}

}
