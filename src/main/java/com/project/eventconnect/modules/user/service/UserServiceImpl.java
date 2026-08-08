package com.project.eventconnect.modules.user.service;

import com.project.eventconnect.modules.user.dto.request.AdminUserRoleStatusRequest;
import com.project.eventconnect.modules.user.dto.request.UpdateUserRequest;
import com.project.eventconnect.modules.user.dto.request.UserRequest;
import com.project.eventconnect.modules.user.dto.response.UserResponse;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.modules.user.exception.UpdateValidationException;
import com.project.eventconnect.modules.user.exception.UserAlreadyExistsException;
import com.project.eventconnect.modules.user.exception.UserNotFoundException;
import com.project.eventconnect.modules.user.mapper.UserMapper;
import com.project.eventconnect.modules.user.repository.UserRepository;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.config.cache_config.CacheConfig;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;


    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.USER_BY_ID_CACHE, key = "#result.id"),
            evict = @CacheEvict(cacheNames = CacheConfig.USER_LIST_CACHE, allEntries = true)
    )
    public UserResponse createUser(UserRequest userRequest) {
        log.info("Normalizing email for new user creation. email={}", userRequest.getEmail());
        final String email = normalizeEmail(userRequest.getEmail());
        userRequest.setEmail(email);
        return userRepository.findByEmailIgnoreCase(email)
                .map(existingUser -> handleExistingUser(existingUser, userRequest, email))
                .orElseGet(() -> createNewUser(userRequest, email));
    }

    private UserResponse handleExistingUser(User existingUser, UserRequest userRequest, String email) {

        if (existingUser.getStatus() != UserStatus.DELETED) {
            log.error("User already exists, userId={}", existingUser.getId());
            throw new UserAlreadyExistsException(email);
        }
        return reactivateUser(existingUser, userRequest, email);
    }

    private UserResponse reactivateUser(User existingUser, UserRequest userRequest, String email) {
        log.info("Reactivating DELETED user. email={}, userId={}", email, existingUser.getId());
        userMapper.updateEntityFromDto(userRequest, existingUser);
        existingUser.setEmail(email);
        existingUser.setStatus(UserStatus.ACTIVE);
        User reactivatedUser = userRepository.save(existingUser);
        log.info("User reactivated successfully. email={}, userId={}", email, reactivatedUser.getId());
        return userMapper.toDto(reactivatedUser);
    }

    private UserResponse createNewUser(UserRequest userRequest, String email) {
        User user = userMapper.toEntity(userRequest);
        User savedUser = userRepository.save(user);
        log.info("User created successfully. email={}, userId={}", email, savedUser.getId());
        return userMapper.toDto(savedUser);
    }


    @Override
    @Cacheable(cacheNames = CacheConfig.USER_LIST_CACHE, key = "#page + '-' + #size")
    public PageModel<UserResponse> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        log.info("fetching all users");
        Page<UserResponse> pageResult = userRepository.findAll(pageable).map(userMapper::toDto);
        return PageModel.from(pageResult);
    }


    @Override
    @Cacheable(cacheNames = CacheConfig.USER_BY_ID_CACHE, key = "#id")
    public UserResponse getActiveUserById(Long id) {
        log.info("Fetching active user with userId={}", id);
        return userRepository.findByIdAndStatus(id, UserStatus.ACTIVE)
                .map(userMapper::toDto)
                .orElseThrow(() -> {
                    log.error("Active user not found for userId={}", id);
                    return new UserNotFoundException(id);
                });
    }

    @Override
    @Caching(
            put = @CachePut(cacheNames = CacheConfig.USER_BY_ID_CACHE, key = "#result.id"),
            evict = @CacheEvict(cacheNames = CacheConfig.USER_LIST_CACHE, allEntries = true)
    )
    public UserResponse updateUserById(Long id, UpdateUserRequest request) {
        boolean hasChanges = false;
        User existingUser = userRepository.findByIdAndStatus(id, UserStatus.ACTIVE)
                .orElseThrow(() -> {
                    log.error("No such user found. userId={}", id);
                    return new UserNotFoundException(id);
                });


        if (request.getEmail() != null) {
            final String newEmail = normalizeEmail(request.getEmail());
            final String currentEmail = normalizeEmail(existingUser.getEmail());
            if (!newEmail.equalsIgnoreCase(currentEmail)) {
                hasChanges = true;
            }
        }

        if (!hasChanges) {
            log.warn("Update request contains no changes for userId={}", existingUser.getId());
            throw new UpdateValidationException("No changes detected. Please provide field with different data.");
        }

        userMapper.partialUpdateEntityFromDto(request, existingUser);
        return userMapper.toDto(userRepository.save(existingUser));
    }

    public UserResponse updateUserByAdmin(Long id, AdminUserRoleStatusRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("User not found for update. userId={}", id);
                    return new UserNotFoundException(id);
                });

        userMapper.adminUpdateEntityFromDto(request, user);
        log.info("Admin updated user successfully. userId={}", user.getId());
        return userMapper.toDto(userRepository.save(user));
    }


    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USER_BY_ID_CACHE, key = "#id"),
            @CacheEvict(cacheNames = CacheConfig.USER_LIST_CACHE, allEntries = true)
    })
    public String deleteUser(Long id) {
        log.info("Delete request for user with userId={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("No such user with userId={}", id);
                    return new UserNotFoundException(id);
                });
        user.setStatus(UserStatus.DELETED);
        userRepository.save(user);
        return "User deleted successfully.";
    }


    private String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Email cannot be null");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

}