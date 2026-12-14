package me.asell.demo_pos.service;

import java.util.List;

import me.asell.demo_pos.dto.request.UserCreateRequest;
import me.asell.demo_pos.dto.request.UserUpdateRequest;
import me.asell.demo_pos.dto.response.UserResponse;

public interface UserService {

	List<UserResponse> findAll();

	UserResponse findById(Long id);

	UserResponse create(UserCreateRequest request);

	UserResponse update(Long id, UserUpdateRequest request);

	void updateStatus(Long id, boolean active);
}
