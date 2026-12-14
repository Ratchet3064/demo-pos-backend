package me.asell.demo_pos.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.LoginRequest;
import me.asell.demo_pos.dto.response.AuthResponse;
import me.asell.demo_pos.dto.response.UserResponse;
import me.asell.demo_pos.exception.ResourceNotFoundException;
import me.asell.demo_pos.mapper.UserMapper;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.security.JwtService;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.security.UserPrincipal;
import me.asell.demo_pos.service.AuthService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final UserRepository userRepository;
	private final UserMapper userMapper;

	@Override
	public AuthResponse login(LoginRequest request) {
		// Throws BadCredentialsException / DisabledException -> 401 via GlobalExceptionHandler
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(request.username().trim(), request.password()));
		UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();

		String token = jwtService.generateToken(principal);
		log.info("User '{}' logged in", principal.getUsername());
		return AuthResponse.bearer(token, jwtService.getExpirationSeconds(), loadUser(principal.getId()));
	}

	@Override
	public UserResponse currentUser() {
		return loadUser(SecurityUtils.currentUser().getId());
	}

	private UserResponse loadUser(Long id) {
		return userRepository.findById(id)
				.map(userMapper::toResponse)
				.orElseThrow(() -> new ResourceNotFoundException("User", id));
	}
}
