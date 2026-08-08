package com.project.eventconnect.modules.user.controller;


import com.project.eventconnect.modules.user.dto.request.AdminUserRoleStatusRequest;
import com.project.eventconnect.modules.user.dto.request.UpdateUserRequest;
import com.project.eventconnect.modules.user.dto.request.UserRequest;
import com.project.eventconnect.modules.user.dto.response.UserResponse;
import com.project.eventconnect.modules.user.service.UserService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserService userService;

    @PostMapping("/create-user")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> createUser(@RequestBody @Valid UserRequest request) {
        UserResponse response = userService.createUser(request);
        return ApiResponse.success(response);
    }

    @GetMapping("/admin/get-users")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<UserResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {

        PageModel<UserResponse> users = userService.getAllUsers(page, size);
        return ApiResponse.success(users);
    }

    @GetMapping("/user/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<UserResponse> getUserById(@PathVariable("id") Long userId) {
        UserResponse user = userService.getActiveUserById(userId);
        return ApiResponse.success(user);
    }

    @PostMapping("/update-user/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> updateUserById(@PathVariable("id") Long userId, @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.success(userService.updateUserById(userId, request));
    }

    @PostMapping("/delete-user/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public String deleteUser(@PathVariable Long id) {
        return userService.deleteUser(id);
    }


    @PostMapping("/admin/update-user/{id}")
    @ResponseStatus(HttpStatus.OK)
    public UserResponse updateUser(@PathVariable("id") Long userId, @RequestBody AdminUserRoleStatusRequest request) {
        return userService.updateUserByAdmin(userId, request);
    }


}
