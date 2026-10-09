package com.travelplan.userservice.repository;

import com.travelplan.userservice.models.User;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByEmail(final String email);

    Optional<User> findByUsername(final String username);

    boolean existsByUsername(final String username);

    boolean existsByEmail(final String email);

}
