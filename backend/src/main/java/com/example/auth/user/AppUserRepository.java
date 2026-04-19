package com.example.auth.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data repository for database access related to {@link AppUser}.
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    /**
     * Looks up a user by email address.
     *
     * @param email user's email address
     * @return matching user if one exists
     */
    Optional<AppUser> findByEmail(String email);
}
