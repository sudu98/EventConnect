package com.project.eventconnect.modules.user.service;

import com.project.eventconnect.modules.user.dto.request.AdminUserRoleStatusRequest;
import com.project.eventconnect.modules.user.dto.request.UpdateUserRequest;
import com.project.eventconnect.modules.user.dto.request.UserRequest;
import com.project.eventconnect.modules.user.dto.response.UserResponse;
import com.project.eventconnect.shared.resource.PageModel;

public interface UserService {

    UserResponse createUser(UserRequest userRequest);

    PageModel<UserResponse> getAllUsers(int page, int size);

    UserResponse getActiveUserById(Long id);

    UserResponse updateUserById(Long id, UpdateUserRequest request);

    UserResponse updateUserByAdmin(Long id, AdminUserRoleStatusRequest request);

    String deleteUser(Long id);


}