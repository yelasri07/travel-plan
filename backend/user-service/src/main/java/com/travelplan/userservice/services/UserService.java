package com.travelplan.userservice.services;

import java.time.Duration;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.userservice.dto.UserDTO.RegisterInput;
import com.travelplan.userservice.dto.UserDTO.UserInput;
import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.exception.BadRequestException;
import com.travelplan.userservice.exception.NotFoundException;
import com.travelplan.userservice.kafka.UserProducer;
import com.travelplan.userservice.mapper.UserMapper;
import com.travelplan.userservice.models.Role;
import com.travelplan.userservice.models.User;
import com.travelplan.userservice.models.enums.RoleName;
import com.travelplan.userservice.repository.RoleRepository;
import com.travelplan.userservice.repository.UserRepository;
import com.travelplan.userservice.restApi.BookingClient;
import com.travelplan.userservice.restApi.PaymentClient;
import com.travelplan.userservice.restApi.TravelClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder encoder;
    private final StringRedisTemplate redisTemplate;
    private final UserProducer userProducer;
    private final TravelClient travelClient;
    private final BookingClient bookingClient;
    private final PaymentClient paymentClient;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(username));

        return user;
    }

    public UserOutput getUser(final String userId) {
        User user = getUserById(userId);
        return UserMapper.toUserOutput(user, null);
    }

    // email is only shown to the user themselves or to an admin
    public UserOutput getUserProfile(final String userId, final String viewerId, final boolean isAdmin) {
        User user = getUserById(userId);
        boolean includeEmail = isAdmin || userId.equals(viewerId);
        return UserMapper.toUserOutput(user, null, includeEmail);
    }

    public Map<String, Long> getStats() {
        return Map.of(
                "total", userRepository.count(),
                "travelers", userRepository.countByRole_Name(RoleName.TRAVELER),
                "managers", userRepository.countByRole_Name(RoleName.TRAVEL_MANAGER),
                "admins", userRepository.countByRole_Name(RoleName.ADMIN));
    }

    public Page<UserOutput> getPaginatedUsers(final Pageable pageable) {
        Page<User> userPage = userRepository.findAll(pageable);
        return userPage.map((user) -> UserMapper.toUserOutput(user, null));
    }

    public User getUserById(final String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Whoops! user not found."));

        return user;
    }

    public User createUser(RegisterInput input) {
        if (!input.role().equals(RoleName.TRAVELER) && !input.role().equals(RoleName.TRAVEL_MANAGER)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Creation account accept only 'TRAVELER' or 'TRAVEL_MANAGER' roles");
        }

        if (userRepository.existsByUsername(input.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
        if (userRepository.existsByEmail(input.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        Role role = roleRepository.findByName(input.role())
                .orElseThrow(() -> new BadRequestException("Role not found in database"));

        User user = User.builder()
                .username(input.username())
                .email(input.email())
                .password(encoder.encode(input.password()))
                .role(role)
                .build();

        User savedUser = userRepository.save(user);

        userProducer.publishRecommendationUserCreation(user.getId());

        return savedUser;
    }

    public UserOutput updateUser(final String id, UserInput updateInput) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!updateInput.username().equals(user.getUsername())
                && userRepository.existsByUsername(updateInput.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
        if (!updateInput.email().equals(user.getEmail()) && userRepository.existsByEmail(updateInput.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        user.setUsername(updateInput.username());
        user.setEmail(updateInput.email());

        User updatedUser = userRepository.save(user);
        return UserMapper.toUserOutput(updatedUser, null);
    }

    // an admin deletes the account of another user
    public void deleteUser(final String userId, final String currentUserId) {
        User user = getUserById(userId);
        if (currentUserId.equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete your account.");
        }
        deleteAccount(user);
    }

    // a traveler or a travel manager deletes their own account
    public void deleteMyAccount(final String currentUserId) {
        User user = getUserById(currentUserId);
        if (user.getRole().getName().equals(RoleName.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An admin cannot delete their own account.");
        }
        deleteAccount(user);
    }

    private void deleteAccount(final User user) {
        // nobody would organize the travel, and the travelers already paid
        if (travelClient.hasUnfinishedTravels(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This account has travels that are not finished. Delete them or wait until they end.");
        }
        // the traveler would lose their money
        if (bookingClient.hasUnfinishedBookings(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This account has bookings that are not finished. Cancel them or wait until the travels end.");
        }
        // the manager could not withdraw their money anymore
        if (paymentClient.hasUnpaidEarnings(user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This account has earnings that are not withdrawn. Withdraw them and wait until the payout is completed.");
        }

        // the token of the user stops working now (api-gateway checks this key)
        redisTemplate.opsForValue().set("deleted-users:" + user.getId(), "true",
                Duration.ofMillis(JwtService.EXPIRATION_TIME + (1000 * 60)));
        userRepository.delete(user);
        userProducer.publishUserDeletion(user.getId());
    }

}
