package com.travelplan.userservice.repository;

import com.travelplan.userservice.models.User;
import com.travelplan.userservice.models.enums.RoleName;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {

    long countByRole_Name(RoleName roleName);

    Optional<User> findByEmail(final String email);

    Optional<User> findByUsername(final String username);

    boolean existsByUsername(final String username);

    boolean existsByEmail(final String email);

}
