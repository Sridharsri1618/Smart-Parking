Spideyy Parking — Multi-Location Smart Parking System

A full-stack smart parking reservation web application covering 10 locations across Chennai (100 total slots). Originally started as a 3-member college mini project on sensor-based parking, it evolved into a multi-location booking platform with server-side pricing, barcode receipts, role-based access control, and an admin sensor dashboard.
Disclaimer: This is a software demonstration project. No physical IoT sensors are connected (sensor readings are simulated via API), and all GPay / Cash transactions are simulated demo payments.

Key Features

• Multi-Location Chennai Coverage & Nearest-Ground Lookup: Covers 10 demo parking grounds (Velachery, Adyar, T. Nagar, Anna Nagar, Guindy, Tambaram, Mylapore, Porur, Egmore, and Thoraipakkam), each with 10 slots. Customers enter a Chennai locality (e.g., Taramani) and the backend finds the nearest ground using coordinate distance calculations (defaulting to Velachery if unknown).
• Live Slot Map & Vehicle Filtering: Real-time color-coded slot grid (Green = Free, Yellow = Reserved, Red = Occupied) with filtering for Bike, Car, EV, and Truck.
• Double-Booking Prevention: Backend transactional slot locking prevents two users from reserving the same slot simultaneously.
• Server-Side ₹ Pricing & Demo Checkout: Hourly rates calculated securely on the server in Indian Rupees (Bike ₹10/hr, Car ₹30/hr, EV ₹40/hr, Truck ₹60/hr), supporting GPay (Demo) and Cash (Pay at Parking) confirmation flows.
• Unique Code 128B Barcode Receipts: Every slot has a permanent, unique barcode (e.g., VEL-01 to THO-10) rendered locally as a scannable SVG graphic on the booking confirmation screen and in Booking History.
• Automatic Expiry & Cancellation: Users can cancel active bookings to free slots immediately, and expired reservations are handled automatically.
• Role-Based Authentication & Admin Dashboard: User registration and login secured with Spring Security (BCrypt), plus a dedicated Admin Dashboard for monitoring occupancy, viewing bookings, and sending simulated IoT sensor updates.

Tech Stack

• Backend: Java 21, Spring Boot, Spring Security, Spring Data JPA / Hibernate
• Database: MySQL (with H2 in-memory database for automated integration tests)
• Frontend: HTML5, CSS3, Vanilla JavaScript, local Code 128B SVG generator
• Tools & Testing: Maven Wrapper, JUnit 5 / Spring Boot Test, Swagger UI (springdoc-openapi), Docker

How to Run


Option 1: Run Without Docker (Local JDK 21 + MySQL)

Make sure JDK 21 and MySQL are installed and running, then run in PowerShell:
powershell
cd backend
$env:DB_URL="jdbc:mysql://localhost:3306/smart_parking?createDatabaseIfNotExist=true"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
.\mvnw.cmd spring-boot:run
Use code with caution.
(To run on a custom port such as 8081, use: .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081")

Option 2: Run With Docker

Set a database password and start the containers in PowerShell:
powershell
$env:DB_PASSWORD="your_mysql_password"
docker compose up --build
Use code with caution.

Admin Account Setup (Optional)

Before starting the application, set environment variables for the admin login (password must be at least 12 characters):
powershell
$env:ADMIN_EMAIL="admin@example.com"
$env:ADMIN_PASSWORD="YourStrongAdminPassword123"
Use code with caution.

Application URLs

• Web Application: http://localhost:8080 (or http://localhost:8081 if custom port is set)
• Swagger API Docs: http://localhost:8080/swagger-ui/index.html

Running Automated Tests

powershell
cd backend
.\mvnw.cmd test
Use code with caution.

Credits

Developed as a college mini project with AI-assisted coding and testing workflows.
