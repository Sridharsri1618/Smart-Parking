package com.example.smartparking;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminAccountLoader implements CommandLineRunner {

	private final UserAccountRepository users;
	private final PasswordEncoder passwordEncoder;
	private final String email;
	private final String password;

	public AdminAccountLoader(
			UserAccountRepository users,
			PasswordEncoder passwordEncoder,
			@Value("${app.admin.email}") String email,
			@Value("${app.admin.password}") String password) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.email = email;
		this.password = password;
	}

	@Override
	public void run(String... args) {
		if (email.isBlank() && password.isBlank()) {
			return;
		}
		if (email.isBlank() || password.isBlank()) {
			throw new IllegalStateException("Set both ADMIN_EMAIL and ADMIN_PASSWORD to create the admin account.");
		}

		String normalizedEmail = email.trim().toLowerCase();
		var existingAccount = users.findByEmail(normalizedEmail);
		if (existingAccount.isPresent()) {
			UserAccount admin = existingAccount.get();
			if (admin.getRole() != UserRole.ADMIN) {
				throw new IllegalStateException("ADMIN_EMAIL is already registered as a standard user.");
			}
			if (!passwordEncoder.matches(password, admin.getPassword())) {
				admin.updatePasswordHash(passwordEncoder.encode(password));
				users.save(admin);
			}
			return;
		}
		if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalStateException(
					"ADMIN_PASSWORD must be at least 12 characters and no more than 72 UTF-8 bytes.");
		}

		users.save(new UserAccount(
				normalizedEmail,
				passwordEncoder.encode(password),
				UserRole.ADMIN));
	}
}
