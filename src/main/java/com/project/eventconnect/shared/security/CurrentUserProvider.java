package com.project.eventconnect.shared.security;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileNotFoundException;
import com.project.eventconnect.modules.attendee_profile.repository.AttendeeProfileRepository;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/**
 * Resolves the caller behind the JWT.
 *
 * <p>{@link com.project.eventconnect.modules.auth.service.CustomUserDetailsService}
 * puts the user's email in the principal name, so every lookup here starts from
 * that email. Endpoints that act "as me" use this instead of taking an id from
 * the request body — an attendee id in a payload is a claim, not a credential.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class CurrentUserProvider {

    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final AttendeeProfileRepository attendeeProfileRepository;

    public User requireUser() {
        Authentication auth = authentication();
        return userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> {
                    // The token is well formed but its subject is gone — that is
                    // a stale credential, not a missing resource, so it answers 401.
                    log.error("Authenticated principal has no matching user record: {}", auth.getName());
                    return new UsernameNotFoundException("Authenticated user no longer exists");
                });
    }

    /** The attendee profile of the caller, or 404 if they never completed one. */
    public AttendeeProfile requireAttendee() {
        User user = requireUser();
        return attendeeProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> {
                    log.warn("No attendee profile for userId={}", user.getId());
                    return new AttendeeProfileNotFoundException(
                            "No attendee profile found for the current user. Create one before continuing.");
                });
    }

    public boolean isAdmin() {
        return authentication().getAuthorities().stream()
                .anyMatch(a -> ADMIN_AUTHORITY.equals(a.getAuthority()));
    }

    private Authentication authentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new AccessDeniedException("Authentication required");
        }
        return auth;
    }
}
