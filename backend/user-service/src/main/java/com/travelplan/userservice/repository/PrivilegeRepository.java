package com.travelplan.userservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.userservice.models.Privilege;
import com.travelplan.userservice.models.enums.PrivilegeName;

public interface PrivilegeRepository extends JpaRepository<Privilege, String> {
    
    Optional<Privilege> findByName(PrivilegeName name);

    boolean existsByName(PrivilegeName name);

}
