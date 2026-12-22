package com.travelplan.userservice.controllers;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.userservice.dto.UserDTO.RegisterInput;
import com.travelplan.userservice.dto.UserDTO.UserInput;
import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.mapper.UserMapper;
import com.travelplan.userservice.services.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/users")
@Slf4j
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasAuthority('USER_CREATE')")
    public ResponseEntity<UserOutput> post(@Valid @RequestBody RegisterInput userInput,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Creating user", requestId);

        UserOutput createdUser = UserMapper.toUserOutput(userService.createUser(userInput), null);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    @GetMapping("/me")
    public UserOutput me(@AuthenticationPrincipal String currentUserId,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Fetching user infos", requestId);
        return userService.getUser(currentUserId);
    }

    @GetMapping("/{id}")
    public UserOutput getUserProfile(@PathVariable String id,
            @AuthenticationPrincipal String currentUserId,
            Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return userService.getUserProfile(id, currentUserId, isAdmin);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('USER_READ')")
    public Map<String, Long> getStats() {
        return userService.getStats();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USER_READ')")
    public ResponseEntity<Page<UserOutput>> getUsers(
            @PageableDefault(page = 0, size = 10) Pageable pageable,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Reading users", requestId);
        Page<UserOutput> users = userService.getPaginatedUsers(pageable);
        return ResponseEntity.ok(users);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    public ResponseEntity<UserOutput> updateUser(
            @PathVariable String id,
            @Valid @RequestBody UserInput updateInput,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Update user started", requestId);
        UserOutput updatedUser = userService.updateUser(id, updateInput);
        return ResponseEntity.ok(updatedUser);
    }

    // a user deletes their own account
    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMyAccount(@AuthenticationPrincipal String currentUserId,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Delete my account started", requestId);
        userService.deleteMyAccount(currentUserId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_DELETE')")
    public ResponseEntity<Void> deleteUser(@PathVariable String id, @AuthenticationPrincipal String currentUserId,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Delete user started", requestId);
        userService.deleteUser(id, currentUserId);
        return ResponseEntity.noContent().build();
    }

}
