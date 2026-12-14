package me.asell.demo_pos.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.asell.demo_pos.dto.request.LoginRequest;
import me.asell.demo_pos.dto.response.AuthResponse;
import me.asell.demo_pos.dto.response.UserResponse;
import me.asell.demo_pos.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@GetMapping("/me")
	public UserResponse me() {
		return authService.currentUser();
	}
}
