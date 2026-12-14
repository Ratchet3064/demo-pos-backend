package me.asell.demo_pos.service;

import me.asell.demo_pos.dto.request.LoginRequest;
import me.asell.demo_pos.dto.response.AuthResponse;
import me.asell.demo_pos.dto.response.UserResponse;

public interface AuthService {

	AuthResponse login(LoginRequest request);

	UserResponse currentUser();
}
