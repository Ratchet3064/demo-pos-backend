package me.asell.demo_pos.service.impl;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.asell.demo_pos.dto.request.UserCreateRequest;
import me.asell.demo_pos.dto.request.UserUpdateRequest;
import me.asell.demo_pos.dto.response.UserResponse;
import me.asell.demo_pos.entity.User;
import me.asell.demo_pos.exception.DuplicateResourceException;
import me.asell.demo_pos.exception.OperationNotAllowedException;
import me.asell.demo_pos.exception.ResourceNotFoundException;
import me.asell.demo_pos.mapper.UserMapper;
import me.asell.demo_pos.repository.UserRepository;
import me.asell.demo_pos.security.SecurityUtils;
import me.asell.demo_pos.service.UserService;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * User management (spec §4.2). Users are never hard-deleted because orders reference them.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

	private final UserRepository userRepository;
	private final UserMapper userMapper;
	private final PasswordEncoder passwordEncoder;

	@Override
	public List<UserResponse> findAll() {
		return userRepository.findAll(Sort.by("fullName")).stream()
				.map(userMapper::toResponse)
				.toList();
	}

	@Override
	public UserResponse findById(Long id) {
		return userMapper.toResponse(getUser(id));
	}

	@Override
	@Transactional
	public UserResponse create(UserCreateRequest request) {
		String username = request.username().trim();
		if (userRepository.existsByUsernameIgnoreCase(username)) {
			throw new DuplicateResourceException("Username '" + username + "' is already taken.");
		}
		User user = userMapper.toEntity(request);
		user.setUsername(username);
		user.setFullName(request.fullName().trim());
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setActive(true);

		User saved = userRepository.save(user);
		log.info("User '{}' ({}) created by '{}'", saved.getUsername(), saved.getRole(),
				SecurityUtils.currentUser().getUsername());
		return userMapper.toResponse(saved);
	}

	@Override
	@Transactional
	public UserResponse update(Long id, UserUpdateRequest request) {
		User user = getUser(id);
		String username = request.username().trim();
		if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, id)) {
			throw new DuplicateResourceException("Username '" + username + "' is already taken.");
		}
		if (isCurrentUser(id) && request.role() != user.getRole()) {
			throw new OperationNotAllowedException("You cannot change your own role.");
		}

		userMapper.updateEntity(request, user);
		user.setUsername(username);
		user.setFullName(request.fullName().trim());
		if (StringUtils.hasText(request.password())) {
			user.setPasswordHash(passwordEncoder.encode(request.password()));
		}
		return userMapper.toResponse(user);
	}

	@Override
	@Transactional
	public void updateStatus(Long id, boolean active) {
		User user = getUser(id);
		if (isCurrentUser(id) && !active) {
			throw new OperationNotAllowedException("You cannot deactivate your own account.");
		}
		user.setActive(active);
		log.info("User '{}' {} by '{}'", user.getUsername(), active ? "activated" : "deactivated",
				SecurityUtils.currentUser().getUsername());
	}

	private User getUser(Long id) {
		return userRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User", id));
	}

	private boolean isCurrentUser(Long id) {
		return SecurityUtils.currentUser().getId().equals(id);
	}
}
