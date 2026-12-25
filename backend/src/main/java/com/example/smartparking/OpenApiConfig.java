package com.example.smartparking;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@Configuration
@OpenAPIDefinition(info = @Info(
		title = "Smart Parking API",
		version = "v1",
		description = "Parking slots, bookings, accounts, and simulated sensor readings"))
public class OpenApiConfig {
}
