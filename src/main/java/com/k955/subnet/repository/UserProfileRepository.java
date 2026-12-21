package com.k955.subnet.repository;

import com.k955.subnet.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    boolean existsByUsername(String username);

    Optional<UserProfile> findByUsernameIgnoreCase(String username);

}
