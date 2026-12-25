const state = {
	csrfToken: "",
	user: null,
	isRegistering: false,
	currentPage: "login",
	nearestGround: null,
	slots: [],
	selectedSlot: null,
	bookingQuote: null,
	bookings: [],
	receipt: null,
	receiptReturnPage: "home"
};

const pageNames = ["login", "home", "booking", "payment", "history", "about", "admin"];
const elements = {
	mainNav: document.querySelector("#main-nav"),
	adminNav: document.querySelector("#admin-nav"),
	sessionLabel: document.querySelector("#session-label"),
	logoutButton: document.querySelector("#logout-button"),
	globalMessage: document.querySelector("#global-message"),
	authForm: document.querySelector("#auth-form"),
	loginTitle: document.querySelector("#login-title"),
	authCopy: document.querySelector("#auth-copy"),
	authSubmit: document.querySelector("#auth-submit"),
	authToggle: document.querySelector("#auth-toggle"),
	authMessage: document.querySelector("#auth-message"),
	areaForm: document.querySelector("#area-form"),
	areaInput: document.querySelector("#area-input"),
	groundName: document.querySelector("#ground-name"),
	groundMessage: document.querySelector("#ground-message"),
	directionsLink: document.querySelector("#directions-link"),
	slotGrid: document.querySelector("#slot-grid"),
	slotsMessage: document.querySelector("#slots-message"),
	vehicleFilter: document.querySelector("#vehicle-filter"),
	bookingGroundName: document.querySelector("#booking-ground-name"),
	bookingSlotDetails: document.querySelector("#booking-slot-details"),
	bookingBarcodeGraphic: document.querySelector("#booking-barcode-graphic"),
	bookingBarcodeValue: document.querySelector("#booking-barcode-value"),
	durationHours: document.querySelector("#duration-hours"),
	bookingRate: document.querySelector("#booking-rate"),
	bookingTotal: document.querySelector("#booking-total"),
	proceedToPayment: document.querySelector("#proceed-to-payment"),
	paymentOptionsView: document.querySelector("#payment-options-view"),
	paymentBack: document.querySelector("#payment-back"),
	paymentSummary: document.querySelector("#payment-summary"),
	payGpayButton: document.querySelector("#pay-gpay-button"),
	payCashButton: document.querySelector("#pay-cash-button"),
	paymentError: document.querySelector("#payment-error"),
	receiptView: document.querySelector("#receipt-view"),
	receiptStatusBanner: document.querySelector("#receipt-status-banner"),
	receiptBookingId: document.querySelector("#receipt-booking-id"),
	receiptGround: document.querySelector("#receipt-ground"),
	receiptSlotVehicle: document.querySelector("#receipt-slot-vehicle"),
	receiptTotal: document.querySelector("#receipt-total"),
	receiptPayment: document.querySelector("#receipt-payment"),
	receiptBookedAt: document.querySelector("#receipt-booked-at"),
	receiptExpiresAt: document.querySelector("#receipt-expires-at"),
	receiptBarcodeGraphic: document.querySelector("#receipt-barcode-graphic"),
	receiptBarcodeValue: document.querySelector("#receipt-barcode-value"),
	receiptDone: document.querySelector("#receipt-done"),
	bookingList: document.querySelector("#booking-list"),
	dashboardStats: document.querySelector("#dashboard-stats"),
	adminSlots: document.querySelector("#admin-slots"),
	adminBookings: document.querySelector("#admin-bookings")
};

const rupeeFormatter = new Intl.NumberFormat("en-IN", {
	style: "currency",
	currency: "INR",
	maximumFractionDigits: 0
});

function formatRupees(amount) {
	return rupeeFormatter.format(amount);
}

async function request(path, options = {}) {
	const headers = new Headers(options.headers || {});
	if (options.body && !headers.has("Content-Type")) {
		headers.set("Content-Type", "application/json");
	}
	if (options.method && options.method !== "GET" && state.csrfToken) {
		headers.set("X-XSRF-TOKEN", state.csrfToken);
	}
	const response = await fetch(path, {
		...options,
		headers,
		credentials: "same-origin"
	});
	const contentType = response.headers.get("content-type") || "";
	const data = contentType.includes("json") ? await response.json() : null;
	if (!response.ok) {
		const fallbackMessage = response.status === 401 && path === "/api/auth/login"
			? "Email or password is incorrect."
			: response.statusText || "Request failed";
		const error = new Error(data?.detail || data?.message || fallbackMessage);
		error.status = response.status;
		throw error;
	}
	return data;
}

async function loadCsrfToken() {
	const token = await request("/api/auth/csrf");
	state.csrfToken = token.token;
}

function showMessage(element, message = "") {
	element.textContent = message;
}

function showGlobalError(error) {
	showMessage(elements.globalMessage, error.message);
}

function formatTime(value) {
	return new Intl.DateTimeFormat(undefined, {
		dateStyle: "medium",
		timeStyle: "short"
	}).format(new Date(value));
}

function escapeHtml(value) {
	return String(value).replace(/[&<>"']/g, character => ({
		"&": "&amp;",
		"<": "&lt;",
		">": "&gt;",
		'"': "&quot;",
		"'": "&#39;"
	})[character]);
}

function vehicleLabel(type) {
	return ({ BIKE: "Bike", CAR: "Car", TRUCK: "Truck", EV: "Electric vehicle" })[type] || type;
}

function vehicleIcon(type) {
	return ({ BIKE: "⌁", CAR: "▰", TRUCK: "▰", EV: "ϟ" })[type] || "▰";
}

function navigateTo(page, options = {}) {
	let target = pageNames.includes(page) ? page : "login";
	if (!state.user && target !== "login") {
		showMessage(elements.authMessage, "Sign in to enter Spideyy Parking.");
		target = "login";
	}
	if (target === "admin" && state.user?.role !== "ADMIN") {
		target = "home";
	}
	if (target === "booking" && !state.selectedSlot) {
		target = "home";
	}
	if (target === "payment" && !state.receipt && !state.bookingQuote) {
		target = "home";
	}

	state.currentPage = target;
	for (const name of pageNames) {
		document.querySelector(`#${name}-page`).hidden = name !== target;
	}
	elements.mainNav.hidden = !state.user;
	elements.adminNav.hidden = state.user?.role !== "ADMIN";
	elements.logoutButton.hidden = !state.user;
	elements.sessionLabel.textContent = state.user ? state.user.email : "Guest";
	for (const link of elements.mainNav.querySelectorAll("[data-page]")) {
		if (link.dataset.page === target) {
			link.setAttribute("aria-current", "page");
		} else {
			link.removeAttribute("aria-current");
		}
	}

	if (options.updateHistory !== false) {
		const hash = `#${target}`;
		if (location.hash !== hash) {
			history.pushState({ page: target }, "", hash);
		}
	}
	showMessage(elements.globalMessage);

	if (target === "home") loadSlots().catch(showGlobalError);
	if (target === "history") loadBookings().catch(showGlobalError);
	if (target === "admin") loadDashboard().catch(showGlobalError);
	if (target === "payment") renderPaymentPage();
}

async function loadSlots() {
	if (!state.user || !state.nearestGround) return;
	const filter = elements.vehicleFilter.value;
	const query = filter ? `?vehicleType=${encodeURIComponent(filter)}` : "";
	const allSlots = await request(`/api/slots${query}`);
	state.slots = allSlots;
	const groundSlots = allSlots.filter(slot => slot.groundId === state.nearestGround.id);
	elements.slotGrid.replaceChildren();
	if (!groundSlots.length) {
		elements.slotsMessage.textContent = "No spaces match this vehicle filter.";
		return;
	}

	elements.slotsMessage.textContent = "";
	for (const slot of groundSlots) {
		const card = document.createElement("article");
		card.className = `slot-card ${slot.status.toLowerCase()}`;
		const bookingButton = slot.status === "FREE"
			? `<button class="button button-primary button-small" data-book-slot="${slot.id}" type="button">Reserve</button>`
			: "";
		card.innerHTML = `
			<div class="slot-card-top">
				<strong class="slot-code">${escapeHtml(slot.slotCode)}</strong>
				<span class="slot-icon" aria-hidden="true">${vehicleIcon(slot.vehicleType)}</span>
			</div>
			<p class="slot-type">${escapeHtml(vehicleLabel(slot.vehicleType))}</p>
			<p class="slot-rate">${formatRupees(slot.hourlyRateRupees)}/hr</p>
			<span class="slot-state">${escapeHtml(slot.status.toLowerCase())}</span>
			${bookingButton}`;
		elements.slotGrid.append(card);
	}
}

async function loadNearestGround(area) {
	const normalizedArea = area.trim();
	const query = normalizedArea ? `?area=${encodeURIComponent(normalizedArea)}` : "";
	const nearest = await request(`/api/grounds/nearest${query}`);
	state.nearestGround = nearest.ground;
	elements.groundName.textContent = nearest.ground.name;
	elements.groundMessage.textContent = nearest.usedDefaultArea
		? nearest.message
		: `${nearest.message} About ${nearest.distanceKm} km away.`;
	elements.directionsLink.href = nearest.ground.directionsUrl;
	await loadSlots();
}

function setAuthState(user) {
	state.user = user;
	elements.mainNav.hidden = !user;
	elements.logoutButton.hidden = !user;
	elements.adminNav.hidden = user?.role !== "ADMIN";
	elements.sessionLabel.textContent = user ? user.email : "Guest";
}

async function openBooking(slotId) {
	const slot = state.slots.find(item => item.id === slotId);
	if (!slot || slot.status !== "FREE") {
		showGlobalError(new Error("This parking slot is no longer available."));
		await loadSlots();
		return;
	}

	state.selectedSlot = slot;
	state.bookingQuote = null;
	elements.durationHours.value = "2";
	elements.bookingGroundName.textContent = slot.groundName;
	elements.bookingSlotDetails.textContent =
		`${slot.slotCode} · ${vehicleLabel(slot.vehicleType)} · ${slot.groundArea}`;
	elements.bookingBarcodeValue.textContent = slot.barcodeValue;
	elements.bookingBarcodeGraphic.replaceChildren(
		window.SpideyyBarcode.createCode128Svg(slot.barcodeValue));
	elements.proceedToPayment.disabled = true;
	navigateTo("booking");
	await refreshBookingQuote();
}

async function refreshBookingQuote() {
	if (!state.selectedSlot) return;
	state.bookingQuote = null;
	elements.proceedToPayment.disabled = true;
	try {
		const durationHours = Number(elements.durationHours.value);
		const quote = await request(
			`/api/slots/${state.selectedSlot.id}/quote?durationHours=${durationHours}`);
		state.bookingQuote = quote;
		elements.bookingRate.textContent =
			`Hourly rate: ${formatRupees(quote.hourlyRateRupees)}/hr`;
		elements.bookingTotal.textContent = `Total: ${formatRupees(quote.totalAmountRupees)}`;
		elements.proceedToPayment.disabled = false;
	} catch (error) {
		showGlobalError(error);
	}
}

function renderPaymentPage() {
	const hasReceipt = Boolean(state.receipt);
	elements.paymentOptionsView.hidden = hasReceipt;
	elements.receiptView.hidden = !hasReceipt;
	showMessage(elements.paymentError);
	if (hasReceipt) {
		renderReceipt(state.receipt);
		return;
	}
	const quote = state.bookingQuote;
	elements.paymentSummary.textContent =
		`${state.selectedSlot.groundName} · ${quote.slotCode} · `
		+ `${vehicleLabel(quote.vehicleType)} · ${quote.durationHours} hour(s) · `
		+ `${formatRupees(quote.totalAmountRupees)}`;
	elements.payGpayButton.textContent =
		`Pay ${formatRupees(quote.totalAmountRupees)} (Demo)`;
}

function paymentMethodLabel(method) {
	if (method === "GPAY_DEMO") return "GPay (Demo)";
	if (method === "CASH") return "Cash";
	return "Not recorded";
}

function paymentStatusLabel(status) {
	if (status === "PAID") return "PAID";
	if (status === "PAY_AT_PARKING") return "Pay at Parking";
	return "Not recorded";
}

function bookingStatusLabel(booking) {
	if (booking.status === "CONFIRMED" && booking.paymentStatus === "PAY_AT_PARKING") {
		return "CONFIRMED (Pay at Parking)";
	}
	return booking.status;
}

function renderReceipt(booking) {
	elements.receiptStatusBanner.textContent = booking.status === "CONFIRMED"
		? booking.paymentStatus === "PAID"
			? "Booking Confirmed / Payment Done"
			: "Booking Confirmed"
		: `Booking ${String(booking.status).toLowerCase()}`;
	elements.receiptBookingId.textContent = booking.id;
	elements.receiptGround.textContent = booking.groundName;
	elements.receiptSlotVehicle.textContent =
		`${booking.slotCode} · ${vehicleLabel(booking.vehicleType)}`;
	elements.receiptTotal.textContent = booking.totalAmountRupees == null
		? "Payment details not recorded"
		: formatRupees(booking.totalAmountRupees);
	elements.receiptPayment.textContent =
		`${paymentMethodLabel(booking.paymentMethod)} · ${paymentStatusLabel(booking.paymentStatus)}`;
	elements.receiptBookedAt.textContent = formatTime(booking.bookedAt);
	elements.receiptExpiresAt.textContent = formatTime(booking.expiresAt);
	elements.receiptBarcodeValue.textContent = booking.barcodeValue || "Barcode unavailable";
	elements.receiptBarcodeGraphic.replaceChildren();
	if (booking.barcodeValue) {
		elements.receiptBarcodeGraphic.append(
			window.SpideyyBarcode.createCode128Svg(booking.barcodeValue));
	}
}

async function confirmBooking(paymentMethod) {
	if (!state.bookingQuote || !state.selectedSlot) return;
	elements.payGpayButton.disabled = true;
	elements.payCashButton.disabled = true;
	showMessage(elements.paymentError);
	try {
		const booking = await request("/api/bookings", {
			method: "POST",
			body: JSON.stringify({
				slotId: state.bookingQuote.slotId,
				durationHours: state.bookingQuote.durationHours,
				paymentMethod
			})
		});
		state.receipt = booking;
		state.receiptReturnPage = "home";
		state.bookingQuote = null;
		navigateTo("payment");
	} catch (error) {
		showMessage(elements.paymentError, error.message);
	} finally {
		elements.payGpayButton.disabled = false;
		elements.payCashButton.disabled = false;
	}
	if (!state.receipt) return;
	try {
		await Promise.all([loadSlots(), loadBookings()]);
		if (state.user?.role === "ADMIN") await loadDashboard();
	} catch (error) {
		showGlobalError(error);
	}
}

async function loadBookings() {
	const bookings = await request("/api/bookings");
	state.bookings = bookings;
	renderBookingList();
}

function renderBookingList() {
	elements.bookingList.replaceChildren();
	if (!state.bookings.length) {
		elements.bookingList.textContent = "No bookings yet. Choose a free spot to get started.";
		return;
	}

	for (const booking of state.bookings) {
		const row = document.createElement("article");
		row.className = "booking-row";
		const amount = booking.totalAmountRupees == null
			? "Payment details not recorded"
			: `${formatRupees(booking.totalAmountRupees)} · ${paymentMethodLabel(booking.paymentMethod)} · ${paymentStatusLabel(booking.paymentStatus)}`;
		const actions = [];
		if (booking.barcodeValue) {
			actions.push(`<button class="button button-outline button-small" data-view-receipt="${escapeHtml(booking.id)}" type="button">View receipt</button>`);
		}
		if (["ACTIVE", "CONFIRMED"].includes(booking.status)) {
			actions.push(`<button class="button button-outline button-small" data-cancel-booking="${escapeHtml(booking.id)}" type="button">Cancel</button>`);
		} else {
			actions.push(`<span class="booking-state">${escapeHtml(booking.status.toLowerCase())}</span>`);
		}
		row.innerHTML = `
			<div>
				<strong>${escapeHtml(booking.slotCode)} · ${escapeHtml(vehicleLabel(booking.vehicleType))}</strong>
				<small>${escapeHtml(booking.groundName)} · Booked ${formatTime(booking.bookedAt)}</small>
				<small>${escapeHtml(bookingStatusLabel(booking))} · ${escapeHtml(amount)}</small>
				<small>ID: ${escapeHtml(booking.id)} · Expires ${formatTime(booking.expiresAt)}</small>
			</div>
			<div class="booking-actions">${actions.join("")}</div>`;
		elements.bookingList.append(row);
	}
}

async function loadDashboard() {
	const dashboard = await request("/api/admin/dashboard");
	const stats = [
		["Total spaces", dashboard.totalSlots],
		["Free", dashboard.freeSlots],
		["Occupied", dashboard.occupiedSlots],
		["Reserved", dashboard.reservedSlots],
		["Sensors offline", dashboard.offlineSensors]
	];
	elements.dashboardStats.innerHTML = stats.map(([label, value]) => `
		<div class="stat-card"><strong>${value}</strong><span>${label}</span></div>`).join("");
	elements.adminSlots.replaceChildren();
	for (const slot of dashboard.slots) {
		const row = document.createElement("div");
		row.className = "admin-slot-row";
		row.innerHTML = `
			<div><strong>${escapeHtml(slot.slotCode)}</strong>
			<small>${escapeHtml(slot.groundName)} · ${escapeHtml(slot.status)} · sensor ${escapeHtml(slot.sensorStatus || "UNKNOWN")}</small></div>
			<button class="button button-outline button-small" data-simulate-slot="${escapeHtml(slot.slotCode)}" data-occupied="${slot.status !== "OCCUPIED"}" type="button">
				Simulate ${slot.status === "OCCUPIED" ? "free" : "occupied"}
			</button>`;
		elements.adminSlots.append(row);
	}
	renderAdminBookings(dashboard.bookings);
}

function renderAdminBookings(bookings) {
	elements.adminBookings.replaceChildren();
	if (!bookings.length) {
		elements.adminBookings.textContent = "No bookings to show.";
		return;
	}
	for (const booking of bookings.slice(0, 8)) {
		const row = document.createElement("article");
		row.className = "booking-row";
		const amount = booking.totalAmountRupees == null
			? "Payment details not recorded"
			: `${formatRupees(booking.totalAmountRupees)} · ${paymentMethodLabel(booking.paymentMethod)} · ${paymentStatusLabel(booking.paymentStatus)}`;
		const cancelButton = ["ACTIVE", "CONFIRMED"].includes(booking.status)
			? `<button class="button button-outline button-small" data-admin-cancel="${escapeHtml(booking.id)}" type="button">Cancel</button>`
			: `<span class="booking-state">${escapeHtml(booking.status.toLowerCase())}</span>`;
		row.innerHTML = `
			<div><strong>${escapeHtml(booking.slotCode)} · ${escapeHtml(booking.vehicleType)}</strong>
			<small>${escapeHtml(booking.groundName)} · ${escapeHtml(bookingStatusLabel(booking))}</small>
			<small>${escapeHtml(amount)} · expires ${formatTime(booking.expiresAt)}</small></div>
			${cancelButton}`;
		elements.adminBookings.append(row);
	}
}

async function refreshCurrentUser() {
	try {
		setAuthState(await request("/api/auth/me"));
		return true;
	} catch (error) {
		setAuthState(null);
		if (error.status !== 401) showGlobalError(error);
		return false;
	}
}

elements.authForm.addEventListener("submit", async event => {
	event.preventDefault();
	showMessage(elements.authMessage);
	const form = new FormData(elements.authForm);
	const credentials = {
		email: form.get("email"),
		password: form.get("password")
	};
	try {
		if (state.isRegistering) {
			await request("/api/auth/register", {
				method: "POST",
				body: JSON.stringify(credentials)
			});
		}
		setAuthState(await request("/api/auth/login", {
			method: "POST",
			body: JSON.stringify(credentials)
		}));
		elements.authForm.reset();
		showMessage(elements.authMessage);
		await loadNearestGround(elements.areaInput?.value || "");
		navigateTo(state.user.role === "ADMIN" ? "admin" : "home");
	} catch (error) {
		showMessage(elements.authMessage, error.message);
	}
});

elements.authToggle.addEventListener("click", () => {
	state.isRegistering = !state.isRegistering;
	elements.loginTitle.textContent = state.isRegistering ? "Create your account" : "Welcome back";
	elements.authCopy.textContent = state.isRegistering
		? "Create a user account to enter Spideyy Parking."
		: "Sign in to enter Spideyy Parking.";
	elements.authSubmit.textContent = state.isRegistering ? "Create account" : "Sign in";
	elements.authToggle.textContent = state.isRegistering
		? "Already registered? Sign in"
		: "New here? Create an account";
});

elements.logoutButton.addEventListener("click", async () => {
	try {
		await request("/api/auth/logout", { method: "POST" });
		setAuthState(null);
		state.selectedSlot = null;
		state.bookingQuote = null;
		state.receipt = null;
		elements.authForm.reset();
		navigateTo("login");
		await loadCsrfToken();
	} catch (error) {
		showGlobalError(error);
	}
});

document.addEventListener("click", event => {
	const link = event.target.closest("[data-page]");
	if (!link) return;
	event.preventDefault();
	navigateTo(link.dataset.page);
});

elements.areaForm.addEventListener("submit", async event => {
	event.preventDefault();
	try {
		await loadNearestGround(elements.areaInput.value);
	} catch (error) {
		showGlobalError(error);
	}
});

elements.vehicleFilter.addEventListener("change", () => loadSlots().catch(showGlobalError));

elements.slotGrid.addEventListener("click", event => {
	const button = event.target.closest("[data-book-slot]");
	if (!button) return;
	openBooking(Number(button.dataset.bookSlot)).catch(showGlobalError);
});

elements.durationHours.addEventListener("change", () => refreshBookingQuote());
elements.proceedToPayment.addEventListener("click", () => {
	if (!state.bookingQuote) return;
	state.receipt = null;
	navigateTo("payment");
});
elements.paymentBack.addEventListener("click", () => {
	if (state.receipt) {
		const returnPage = state.receiptReturnPage;
		state.receipt = null;
		navigateTo(returnPage);
		return;
	}
	navigateTo("booking");
});
elements.payGpayButton.addEventListener("click", () => confirmBooking("GPAY_DEMO"));
elements.payCashButton.addEventListener("click", () => confirmBooking("CASH"));
elements.receiptDone.addEventListener("click", () => {
	const returnPage = state.receiptReturnPage;
	state.receipt = null;
	navigateTo(returnPage);
});

elements.bookingList.addEventListener("click", async event => {
	const receiptButton = event.target.closest("[data-view-receipt]");
	if (receiptButton) {
		const booking = state.bookings.find(item => item.id === receiptButton.dataset.viewReceipt);
		if (booking) {
			state.receipt = booking;
			state.receiptReturnPage = "history";
			navigateTo("payment");
		}
		return;
	}
	const cancelButton = event.target.closest("[data-cancel-booking]");
	if (!cancelButton) return;
	try {
		await request(`/api/bookings/${encodeURIComponent(cancelButton.dataset.cancelBooking)}`, {
			method: "DELETE"
		});
		await Promise.all([loadSlots(), loadBookings()]);
	} catch (error) {
		showGlobalError(error);
	}
});

elements.adminSlots.addEventListener("click", async event => {
	const button = event.target.closest("[data-simulate-slot]");
	if (!button) return;
	try {
		await request(`/api/admin/sensors/${encodeURIComponent(button.dataset.simulateSlot)}/reading`, {
			method: "POST",
			body: JSON.stringify({ occupied: button.dataset.occupied === "true" })
		});
		await Promise.all([loadSlots(), loadDashboard()]);
	} catch (error) {
		showGlobalError(error);
	}
});

elements.adminBookings.addEventListener("click", async event => {
	const button = event.target.closest("[data-admin-cancel]");
	if (!button) return;
	try {
		await request(`/api/admin/bookings/${encodeURIComponent(button.dataset.adminCancel)}/cancel`, {
			method: "POST",
			body: "{}"
		});
		await Promise.all([loadSlots(), loadDashboard(), loadBookings()]);
	} catch (error) {
		showGlobalError(error);
	}
});

window.addEventListener("popstate", () => {
	const page = location.hash.slice(1) || (state.user ? "home" : "login");
	navigateTo(page, { updateHistory: false });
});

async function start() {
	try {
		await loadCsrfToken();
		const authenticated = await refreshCurrentUser();
		if (!authenticated) {
			navigateTo("login", { updateHistory: false });
			return;
		}
		await loadNearestGround("");
		const requestedPage = location.hash.slice(1);
		const defaultPage = state.user.role === "ADMIN" ? "admin" : "home";
		navigateTo(pageNames.includes(requestedPage) ? requestedPage : defaultPage, {
			updateHistory: false
		});
		window.setInterval(() => {
			if (state.currentPage === "home") loadSlots().catch(showGlobalError);
			if (state.currentPage === "admin") loadDashboard().catch(showGlobalError);
		}, 5000);
	} catch (error) {
		showGlobalError(error);
	}
}

start();
