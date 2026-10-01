package com.travelplan.userservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.userservice.models.Role;
import com.travelplan.userservice.models.enums.RoleName;

public interface RoleRepository extends JpaRepository<Role, String> {

    Optional<Role> findByName(RoleName name);

    boolean existsByName(RoleName name);

}
