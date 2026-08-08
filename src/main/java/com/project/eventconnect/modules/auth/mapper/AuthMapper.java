package com.project.eventconnect.modules.auth.mapper;

import com.project.eventconnect.modules.auth.dto.response.AuthResponse;
import com.project.eventconnect.modules.auth.dto.response.RegisterResponse;
import com.project.eventconnect.modules.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    @Mapping(target = "accessToken", ignore = true)
    @Mapping(target = "expiresIn", ignore = true)
    @Mapping(target = "refreshToken", ignore = true)
    @Mapping(target = "userId", source = "id")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "role", source = "roleRequest")
    AuthResponse toAuthResponse(User user);

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "role", source = "roleRequest")
    @Mapping(target = "message", ignore = true)
    RegisterResponse toRegisterResponse(User user);
}