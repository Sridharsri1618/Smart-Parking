package com.example.smartparking;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final UserAccountRepository users;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final ChangeSessionIdAuthenticationStrategy sessionAuthenticationStrategy;

	public AuthController(
			UserAccountRepository users,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			ChangeSessionIdAuthenticationStrategy sessionAuthenticationStrategy) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
	}

	@GetMapping("/csrf")
	public CsrfToken csrfToken(CsrfToken csrfToken) {
		return csrfToken;
	}

	@PostMapping("/register")
	public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
		String email = request.email().trim().toLowerCase();
		validatePasswordLength(request.password());
		if (users.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
		}

		UserAccount user = users.save(new UserAccount(
				email,
				passwordEncoder.encode(request.password()),
				UserRole.USER));
		return AccountResponse.from(user);
	}

	@PostMapping("/login")
	public AccountResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		validatePasswordLength(request.password());
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(
						request.email().trim().toLowerCase(),
						request.password()));
		sessionAuthenticationStrategy.onAuthentication(authentication, httpRequest, httpResponse);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);
		return AccountResponse.from((UserAccount) authentication.getPrincipal());
	}

	@GetMapping("/me")
	public AccountResponse currentUser(Authentication authentication) {
		return AccountResponse.from((UserAccount) authentication.getPrincipal());
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<LoginErrorResponse> handleAuthenticationFailure(AuthenticationException exception) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(new LoginErrorResponse("Email or password is incorrect."));
	}

	public record RegisterRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 8, max = 128) String password) {
	}

	public record LoginRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 1, max = 128) String password) {
	}

	public record AccountResponse(Long id, String email, UserRole role) {
		static AccountResponse from(UserAccount user) {
			return new AccountResponse(user.getId(), user.getEmail(), user.getRole());
		}
	}

	public record LoginErrorResponse(String message) {
	}

	private void validatePasswordLength(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"Password must be no more than 72 UTF-8 bytes.");
		}
	}
}
