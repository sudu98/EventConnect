package com.project.eventconnect.modules.auth.service;

import com.project.eventconnect.config.security.JwtService;
import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.attendee_profile.repository.AttendeeProfileRepository;
import com.project.eventconnect.modules.auth.dto.request.LoginRequest;
import com.project.eventconnect.modules.auth.dto.request.RegisterRequest;
import com.project.eventconnect.modules.auth.dto.response.AuthResponse;
import com.project.eventconnect.modules.auth.dto.response.RegisterResponse;
import com.project.eventconnect.modules.auth.exception.AuthValidationException;
import com.project.eventconnect.modules.auth.exception.InvalidCredentialsException;
import com.project.eventconnect.modules.auth.mapper.AuthMapper;
import com.project.eventconnect.modules.organizer_profile.entity.Organizer;
import com.project.eventconnect.modules.organizer_profile.enums.OrganizerStatus;
import com.project.eventconnect.modules.organizer_profile.repository.OrganizerRepository;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.modules.user.exception.UserAlreadyExistsException;
import com.project.eventconnect.modules.user.repository.UserRepository;
import com.project.eventconnect.shared.enums.Role;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthenticationServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthMapper authMapper;
    private final AttendeeProfileRepository attendeeProfileRepository;
    private final OrganizerRepository organizerRepository;
    private final RefreshTokenService refreshTokenService;

    private static final String PENDING_PROFILE_IMAGE = "pending";
    private static final String PENDING_TEXT = "pending";
    private static final long PENDING_PAN_NUMBER = 0L;

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        // roleRequest is bound straight from the public endpoint, so without this
        // guard anyone could POST roleRequest=ADMIN and mint themselves a full
        // administrator. Privileged roles come from registerPrivileged only.
        if (request.getRoleRequest() == Role.ADMIN) {
            log.warn("Rejected public signup requesting ADMIN for email: {}", normalizeEmail(request.getEmail()));
            throw new AuthValidationException("You cannot register with that role.");
        }
        return createAccount(request);
    }

    @Override
    public RegisterResponse registerPrivileged(RegisterRequest request) {
        log.info("Privileged registration requested for role: {}", request.getRoleRequest());
        return createAccount(request);
    }

    private RegisterResponse createAccount(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        log.info("User registration request for email: {}", email);
        User user = userRepository.findByEmailIgnoreCase(email)
                .map(existingUser -> reactivateOrRejectExisting(existingUser, request, email))
                .orElseGet(() -> createNewUser(request, email));
        ensureRoleProfile(user);
        log.info("User registered successfully with userId: {} and email: {}", user.getId(), email);
        RegisterResponse response = authMapper.toRegisterResponse(user);
        response.setMessage("Registration successful. Please login to get your access token.");
        return response;
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        log.info("Login attempt for email: {}", email);
        User user = userRepository
                .findByEmailIgnoreCaseAndStatus(email, UserStatus.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Login failed: User not found or inactive for email: {}", email);
                    return new InvalidCredentialsException("Invalid email or password");
                });
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("Login failed: Invalid password for email: {}", email);
            throw new InvalidCredentialsException("Invalid email or password");
        }
        log.info("User logged in successfully with userId: {} and email: {}", user.getId(), email);
        return buildAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse refresh(String refreshToken) {
        // redeem() revokes the presented token, so the response below always
        // carries a brand new one — the client must replace what it stored.
        User user = refreshTokenService.redeem(refreshToken);
        log.info("Access token refreshed for userId: {}", user.getId());
        return buildAuthResponse(user);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }


    private User reactivateOrRejectExisting(User existingUser, RegisterRequest request, String email) {
        if (existingUser.getStatus() != UserStatus.DELETED) {
            log.warn("User already exists with email: {}", email);
            throw new UserAlreadyExistsException(email);
        }
        log.info("Reactivating deleted user with email: {}", email);
        existingUser.setFirstName(request.getFirstName());
        existingUser.setLastName(request.getLastName());
        existingUser.setEmail(email);
        existingUser.setPassword(passwordEncoder.encode(request.getPassword()));
        existingUser.setStatus(UserStatus.ACTIVE);
        existingUser.setRoleRequest(request.getRoleRequest());
        User reactivatedUser = userRepository.save(existingUser);
        log.info("Deleted user reactivated with userId: {}", reactivatedUser.getId());
        return reactivatedUser;
    }

    private User createNewUser(RegisterRequest request, String email) {
        log.info("Creating new user with email: {}", email);
        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRoleRequest(request.getRoleRequest());
        user.setStatus(UserStatus.ACTIVE);
        User savedUser = userRepository.save(user);
        log.info("New user created with userId: {}", savedUser.getId());
        return savedUser;
    }

    private void ensureRoleProfile(User user) {
        Role role = user.getRoleRequest();
        if (role == Role.ATTENDEE) {
            ensureAttendeeProfile(user);
            return;
        }
        if (role == Role.ORGANIZER) {
            ensureOrganizerProfile(user);
        }
    }

    private void ensureAttendeeProfile(User user) {
        if (attendeeProfileRepository.existsByUserId(user.getId())) {
            return;
        }
        AttendeeProfile attendeeProfile = new AttendeeProfile();
        attendeeProfile.setUser(user);
       // attendeeProfile.setProfileImageUrl(PENDING_PROFILE_IMAGE);
        attendeeProfileRepository.save(attendeeProfile);
        log.info("Auto-created attendee profile for userId={}", user.getId());
    }

    private void ensureOrganizerProfile(User user) {
        if (organizerRepository.existsByUserId(user.getId())) {
            return;
        }
        Organizer organizer = new Organizer();
        organizer.setUser(user);
        organizer.setOrganizerStatus(OrganizerStatus.INACTIVE);
        //organizer.setProfileImageUrl(PENDING_PROFILE_IMAGE);
        organizer.setBusinessName(user.getFirstName() + " " + user.getLastName() + " Organizer");
        organizer.setBusinessEmail("pending-user-" + user.getId() + "@example.invalid");
        organizer.setPhoneNum(PENDING_TEXT);
        organizer.setPanNumber(PENDING_PAN_NUMBER);
        organizer.setAddress(PENDING_TEXT);
        organizer.setCity(PENDING_TEXT);
        organizer.setCountry(PENDING_TEXT);
        organizerRepository.save(organizer);
        log.info("Auto-created organizer profile in INACTIVE status for userId={}", user.getId());
    }

    private AuthResponse buildAuthResponse(User user) {
        log.info("Building auth response for userId: {}", user.getId());
        AuthResponse response = authMapper.toAuthResponse(user);
        response.setAccessToken(jwtService.generateToken(user));
        response.setExpiresIn(jwtService.getExpirationMs());
        response.setRefreshToken(refreshTokenService.issue(user));
        log.info("Auth response built successfully");
        return response;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            log.error("Email cannot be null or blank");
            throw new AuthValidationException("Email cannot be null or blank");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}