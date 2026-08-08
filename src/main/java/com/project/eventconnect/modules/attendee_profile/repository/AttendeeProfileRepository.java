package com.project.eventconnect.modules.attendee_profile.repository;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AttendeeProfileRepository extends JpaRepository<AttendeeProfile, Long> {

    Optional<AttendeeProfile> findByUserId(Long userId);
    boolean existsByUserId(Long userId);

}
