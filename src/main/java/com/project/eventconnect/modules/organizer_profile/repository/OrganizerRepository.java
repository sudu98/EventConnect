package com.project.eventconnect.modules.organizer_profile.repository;

import com.project.eventconnect.modules.organizer_profile.entity.Organizer;
import com.project.eventconnect.modules.organizer_profile.enums.OrganizerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrganizerRepository extends JpaRepository<Organizer, Long> {

    boolean existsByUserId(Long userId);

    Optional<Organizer> findByIdAndOrganizerStatus(Long id, OrganizerStatus organizerStatus);

    boolean existsByBusinessEmailIgnoreCase(String businessEmail);

    Optional<Organizer> findByBusinessEmailIgnoreCase(String businessEmail);

    @Query("SELECT COUNT(o) FROM Organizer o")
    long totalOrganizers();

    @Query("SELECT o FROM Organizer o WHERE o.user.id = :userId")
    Optional<Organizer> findByUser_Id(@Param("userId") Long userId);
}