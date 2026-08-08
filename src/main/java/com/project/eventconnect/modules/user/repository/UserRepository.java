package com.project.eventconnect.modules.user.repository;


import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;



public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsById(Long id);

    Optional<User> findByIdAndStatus(Long id, UserStatus status);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCaseAndStatus(String email, UserStatus status);
}
