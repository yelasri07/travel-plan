package com.travelplan.userservice.bootstrap;

import com.travelplan.userservice.models.Privilege;
import com.travelplan.userservice.models.Role;
import com.travelplan.userservice.models.User;
import com.travelplan.userservice.models.enums.PrivilegeName;
import com.travelplan.userservice.models.enums.RoleName;
import com.travelplan.userservice.repository.PrivilegeRepository;
import com.travelplan.userservice.repository.RoleRepository;
import com.travelplan.userservice.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final PrivilegeRepository privilegeRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder encoder;

    private String adminUsername = "admin";
    @Value("${ADMIN_EMAIL:admin@gmail.com}")
    private String adminEmail;
    @Value("${ADMIN_PASSWORD:Admin@07}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting database initialization for privileges and roles...");

        try {
            Map<PrivilegeName, Privilege> privileges = initPrivileges();
            Map<RoleName, Role> roles = initRoles();
            assignPrivilegesToRoles(roles, privileges);
            createAdminAccount(roles.get(RoleName.ADMIN));
        } catch (Exception e) {
            log.error(e.getMessage());
        }

        log.info("Database initialization completed successfully.");
    }

    private Map<PrivilegeName, Privilege> initPrivileges() {
        Map<PrivilegeName, Privilege> privilegeMap = new EnumMap<>(PrivilegeName.class);

        for (PrivilegeName privilegeName : PrivilegeName.values()) {
            Privilege privilege = privilegeRepository.findByName(privilegeName)
                    .orElseGet(() -> privilegeRepository.save(
                            Privilege.builder()
                                    .name(privilegeName)
                                    .build()));
            privilegeMap.put(privilegeName, privilege);
        }

        return privilegeMap;
    }

    private Map<RoleName, Role> initRoles() {
        Map<RoleName, Role> roleMap = new EnumMap<>(RoleName.class);

        for (RoleName roleName : RoleName.values()) {
            Role role = roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(
                            Role.builder()
                                    .name(roleName)
                                    .build()));
            roleMap.put(roleName, role);
        }

        return roleMap;
    }

    private void assignPrivilegesToRoles(Map<RoleName, Role> roles, Map<PrivilegeName, Privilege> privileges) {

        Role adminRole = roles.get(RoleName.ADMIN);
        Role travelerRole = roles.get(RoleName.TRAVELER);
        Role travelManagerRole = roles.get(RoleName.TRAVEL_MANAGER);

        boolean adminUpdated = false;
        boolean travelerUpdated = false;
        boolean travelManagerUpdated = false;

        if (adminRole.getPrivileges() == null)
            adminRole.setPrivileges(new ArrayList<>());
        if (travelerRole.getPrivileges() == null)
            travelerRole.setPrivileges(new ArrayList<>());
        if (travelManagerRole.getPrivileges() == null)
            travelManagerRole.setPrivileges(new ArrayList<>());

        // Admin has all privileges
        for (Privilege privilege : privileges.values()) {
            if (!adminRole.getPrivileges().contains(privilege)) {
                adminRole.getPrivileges().add(privilege);
                adminUpdated = true;
            }
        }

        // Traveler privileges
        List<PrivilegeName> travelerPrivilegeNames = List.of(
                PrivilegeName.TRAVEL_READ,
                PrivilegeName.MEDIA_READ,
                PrivilegeName.BOOKING_CREATE,
                PrivilegeName.PAYMENT_ORDER_CREATE,
                PrivilegeName.FEEDBACK_CREATE,
                PrivilegeName.REPORT_CREATE);

        for (PrivilegeName privilegeName : travelerPrivilegeNames) {
            Privilege privilege = privileges.get(privilegeName);
            if (privilege != null && !travelerRole.getPrivileges().contains(privilege)) {
                travelerRole.getPrivileges().add(privilege);
                travelerUpdated = true;
            }
        }

        // Travel Manager privileges
        List<PrivilegeName> travelManagerPrivilegeNames = List.of(
                PrivilegeName.TRAVEL_CREATE,
                PrivilegeName.TRAVEL_READ,
                PrivilegeName.MEDIA_READ,
                PrivilegeName.MEDIA_CREATE,
                // a manager can book the travels of other managers (not their own: booking-service checks it)
                PrivilegeName.BOOKING_CREATE,
                PrivilegeName.PAYMENT_ORDER_CREATE,
                PrivilegeName.FEEDBACK_CREATE,
                PrivilegeName.REPORT_CREATE);

        for (PrivilegeName privilegeName : travelManagerPrivilegeNames) {
            Privilege privilege = privileges.get(privilegeName);
            if (privilege != null && !travelManagerRole.getPrivileges().contains(privilege)) {
                travelManagerRole.getPrivileges().add(privilege);
                travelManagerUpdated = true;
            }
        }

        if (adminUpdated) {
            roleRepository.save(adminRole);
        }
        if (travelerUpdated) {
            roleRepository.save(travelerRole);
        }

        if (travelManagerUpdated) {
            roleRepository.save(travelManagerRole);
        }
    }

    private void createAdminAccount(Role role) {
        userRepository.findByEmail(adminEmail)
                .orElseGet(() -> {
                    return userRepository.save(User.builder()
                            .username(adminUsername)
                            .email(adminEmail)
                            .password(encoder.encode(adminPassword))
                            .role(role)
                            .build());
                });
    }
}
