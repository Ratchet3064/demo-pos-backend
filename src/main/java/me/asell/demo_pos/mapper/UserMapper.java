package me.asell.demo_pos.mapper;

import me.asell.demo_pos.dto.request.UserCreateRequest;
import me.asell.demo_pos.dto.request.UserUpdateRequest;
import me.asell.demo_pos.dto.response.UserResponse;
import me.asell.demo_pos.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Passwords are never mapped: the service hashes them and sets {@code passwordHash} itself.
 */
@Mapper
public interface UserMapper {

	UserResponse toResponse(User user);

	@Mapping(target = "passwordHash", ignore = true)
	@Mapping(target = "active", ignore = true)
	User toEntity(UserCreateRequest request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "passwordHash", ignore = true)
	@Mapping(target = "active", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	void updateEntity(UserUpdateRequest request, @MappingTarget User user);
}
