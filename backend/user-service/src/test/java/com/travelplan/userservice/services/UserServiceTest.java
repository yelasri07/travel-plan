package com.travelplan.userservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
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

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private UserProducer userProducer;

    @Mock
    private TravelClient travelClient;

    @Mock
    private BookingClient bookingClient;

    @Mock
    private PaymentClient paymentClient;

    @InjectMocks
    private UserService userService;

    private Role defaultRole;
    private User testUser;

    @BeforeEach
    void setUp() {
        defaultRole = Role.builder()
                .id("role-1")
                .name(RoleName.TRAVELER)
                .privileges(List.of())
                .build();

        testUser = User.builder()
                .id("user-123")
                .username("john_doe")
                .email("john@example.com")
                .password("encoded_secret_password")
                .role(defaultRole)
                .build();
        testUser.setCreatedAt(Instant.now());
        testUser.setUpdatedAt(Instant.now());
    }

    @Nested
    @DisplayName("loadUserByUsername Tests")
    class LoadUserByUsernameTests {

        @Test
        @DisplayName("Should return UserDetails when user exists")
        void loadUserByUsername_whenUserExists_shouldReturnUserDetails() {
            // Arrange
            String username = "john_doe";
            when(userRepository.findByUsername(username)).thenReturn(Optional.of(testUser));

            // Act
            UserDetails result = userService.loadUserByUsername(username);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("john_doe");
            verify(userRepository).findByUsername(username);
        }

        @Test
        @DisplayName("Should throw NotFoundException when user does not exist")
        void loadUserByUsername_whenUserNotFound_shouldThrowNotFoundException() {
            // Arrange
            String username = "unknown_user";
            when(userRepository.findByUsername(username)).thenReturn(Optional.empty());

            // Act
            ThrowingCallable act = () -> userService.loadUserByUsername(username);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage(username);
            verify(userRepository).findByUsername(username);
        }
    }

    @Nested
    @DisplayName("getUserById Tests")
    class GetUserByIdTests {

        @Test
        @DisplayName("Should return user when user exists by ID")
        void getUserById_whenUserExists_shouldReturnUser() {
            // Arrange
            String userId = "user-123";
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act
            User result = userService.getUserById(userId);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(userId);
            assertThat(result.getUsername()).isEqualTo("john_doe");
            verify(userRepository).findById(userId);
        }

        @Test
        @DisplayName("Should throw NotFoundException when user does not exist by ID")
        void getUserById_whenUserNotFound_shouldThrowNotFoundException() {
            // Arrange
            String userId = "non-existent-id";
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            // Act
            ThrowingCallable act = () -> userService.getUserById(userId);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Whoops! user not found.");
            verify(userRepository).findById(userId);
        }
    }

    @Nested
    @DisplayName("getUser Tests")
    class GetUserTests {

        @Test
        @DisplayName("Should return UserOutput when user exists")
        void getUser_whenUserExists_shouldReturnUserOutput() {
            // Arrange
            String userId = "user-123";
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act
            UserOutput result = userService.getUser(userId);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.username()).isEqualTo("john_doe");
            assertThat(result.email()).isEqualTo("john@example.com");
            assertThat(result.role()).isEqualTo(RoleName.TRAVELER.toString());
            verify(userRepository).findById(userId);
        }

        @Test
        @DisplayName("Should throw NotFoundException when user does not exist")
        void getUser_whenUserNotFound_shouldThrowNotFoundException() {
            // Arrange
            String userId = "non-existent-id";
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            // Act
            ThrowingCallable act = () -> userService.getUser(userId);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Whoops! user not found.");
            verify(userRepository).findById(userId);
        }
    }

    @Nested
    @DisplayName("getPaginatedUsers Tests")
    class GetPaginatedUsersTests {

        @Test
        @DisplayName("Should return paginated UserOutput list")
        void getPaginatedUsers_whenUsersExist_shouldReturnPageOfUserOutput() {
            // Arrange
            Pageable pageable = PageRequest.of(0, 10);
            User secondUser = User.builder()
                    .id("user-456")
                    .username("jane_doe")
                    .email("jane@example.com")
                    .password("secret")
                    .role(defaultRole)
                    .build();
            Page<User> userPage = new PageImpl<>(List.of(testUser, secondUser), pageable, 2);
            when(userRepository.findAll(pageable)).thenReturn(userPage);

            // Act
            Page<UserOutput> result = userService.getPaginatedUsers(pageable);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getContent().get(0).username()).isEqualTo("john_doe");
            assertThat(result.getContent().get(1).username()).isEqualTo("jane_doe");
            verify(userRepository).findAll(pageable);
        }

        @Test
        @DisplayName("Should return empty page when no users exist")
        void getPaginatedUsers_whenNoUsers_shouldReturnEmptyPage() {
            // Arrange
            Pageable pageable = PageRequest.of(0, 10);
            Page<User> emptyPage = new PageImpl<>(List.of(), pageable, 0);
            when(userRepository.findAll(pageable)).thenReturn(emptyPage);

            // Act
            Page<UserOutput> result = userService.getPaginatedUsers(pageable);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getTotalElements()).isZero();
            assertThat(result.getContent()).isEmpty();
            verify(userRepository).findAll(pageable);
        }
    }

    @Nested
    @DisplayName("createUser Tests")
    class CreateUserTests {

        @Test
        @DisplayName("Should encode password, save user, and return UserOutput on valid input")
        void createUser_whenValidInput_shouldEncodePasswordAndSaveUser() {
            // Arrange
            RegisterInput input = new RegisterInput("john_doe", "john@example.com", "Password123!", RoleName.TRAVELER);
            when(userRepository.existsByUsername("john_doe")).thenReturn(false);
            when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
            when(roleRepository.findByName(RoleName.TRAVELER)).thenReturn(Optional.of(defaultRole));
            when(encoder.encode("Password123!")).thenReturn("encoded_secret_password");
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            // Act
            UserOutput result = UserMapper.toUserOutput(userService.createUser(input), null);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo("user-123");
            assertThat(result.username()).isEqualTo("john_doe");
            assertThat(result.email()).isEqualTo("john@example.com");
            assertThat(result.role()).isEqualTo("TRAVELER");
            verify(userRepository).existsByUsername("john_doe");
            verify(userRepository).existsByEmail("john@example.com");
            verify(roleRepository).findByName(RoleName.TRAVELER);
            verify(encoder).encode("Password123!");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("Should throw Conflict ResponseStatusException when username is already taken")
        void createUser_whenUsernameAlreadyTaken_shouldThrowConflictException() {
            // Arrange
            RegisterInput input = new RegisterInput("john_doe", "john@example.com", "Password123!", RoleName.TRAVELER);
            when(userRepository.existsByUsername("john_doe")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.createUser(input);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(rse.getReason()).isEqualTo("Username is already taken");
                    });
            verify(userRepository).existsByUsername("john_doe");
            verify(userRepository, never()).existsByEmail(any());
            verifyNoInteractions(roleRepository);
            verifyNoInteractions(encoder);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should throw Conflict ResponseStatusException when email is already registered")
        void createUser_whenEmailAlreadyRegistered_shouldThrowConflictException() {
            // Arrange
            RegisterInput input = new RegisterInput("john_doe", "john@example.com", "Password123!", RoleName.TRAVELER);
            when(userRepository.existsByUsername("john_doe")).thenReturn(false);
            when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.createUser(input);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(rse.getReason()).isEqualTo("Email is already registered");
                    });
            verify(userRepository).existsByUsername("john_doe");
            verify(userRepository).existsByEmail("john@example.com");
            verifyNoInteractions(roleRepository);
            verifyNoInteractions(encoder);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should throw BadRequestException when the role is not found")
        void createUser_whenDefaultRoleNotFound_shouldThrowBadRequestException() {
            // Arrange
            RegisterInput input = new RegisterInput("john_doe", "john@example.com", "Password123!", RoleName.TRAVELER);
            when(userRepository.existsByUsername("john_doe")).thenReturn(false);
            when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
            when(roleRepository.findByName(RoleName.TRAVELER)).thenReturn(Optional.empty());

            // Act
            ThrowingCallable act = () -> userService.createUser(input);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("Role not found in database");
            verify(userRepository).existsByUsername("john_doe");
            verify(userRepository).existsByEmail("john@example.com");
            verify(roleRepository).findByName(RoleName.TRAVELER);
            verifyNoInteractions(encoder);
            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updateUser Tests")
    class UpdateUserTests {

        @Test
        @DisplayName("Should throw NotFound ResponseStatusException when user to update does not exist")
        void updateUser_whenUserNotFound_shouldThrowNotFoundException() {
            // Arrange
            String userId = "non-existent-id";
            UserInput input = new UserInput("new_username", "new@example.com");
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            // Act
            ThrowingCallable act = () -> userService.updateUser(userId, input);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                        assertThat(rse.getReason()).isEqualTo("User not found");
                    });
            verify(userRepository).findById(userId);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should throw Conflict ResponseStatusException when new username is already taken")
        void updateUser_whenNewUsernameAlreadyTaken_shouldThrowConflictException() {
            // Arrange
            String userId = "user-123";
            UserInput input = new UserInput("taken_username", "john@example.com");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.existsByUsername("taken_username")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.updateUser(userId, input);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(rse.getReason()).isEqualTo("Username is already taken");
                    });
            verify(userRepository).findById(userId);
            verify(userRepository).existsByUsername("taken_username");
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should throw Conflict ResponseStatusException when new email is already registered")
        void updateUser_whenNewEmailAlreadyRegistered_shouldThrowConflictException() {
            // Arrange
            String userId = "user-123";
            UserInput input = new UserInput("john_doe", "taken@example.com");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.updateUser(userId, input);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(rse.getReason()).isEqualTo("Email is already registered");
                    });
            verify(userRepository).findById(userId);
            verify(userRepository, never()).existsByUsername(any());
            verify(userRepository).existsByEmail("taken@example.com");
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should update user successfully when username and email are unchanged")
        void updateUser_whenUsernameAndEmailUnchanged_shouldUpdateAndReturnUserOutput() {
            // Arrange
            String userId = "user-123";
            UserInput input = new UserInput("john_doe", "john@example.com");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(testUser)).thenReturn(testUser);

            // Act
            UserOutput result = userService.updateUser(userId, input);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.username()).isEqualTo("john_doe");
            assertThat(result.email()).isEqualTo("john@example.com");
            verify(userRepository).findById(userId);
            verify(userRepository, never()).existsByUsername(any());
            verify(userRepository, never()).existsByEmail(any());
            verify(userRepository).save(testUser);
        }

        @Test
        @DisplayName("Should update user successfully when username and email are changed and available")
        void updateUser_whenUsernameAndEmailChangedAndAvailable_shouldUpdateAndReturnUserOutput() {
            // Arrange
            String userId = "user-123";
            UserInput input = new UserInput("new_john", "new_john@example.com");
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.existsByUsername("new_john")).thenReturn(false);
            when(userRepository.existsByEmail("new_john@example.com")).thenReturn(false);
            when(userRepository.save(testUser)).thenReturn(testUser);

            // Act
            UserOutput result = userService.updateUser(userId, input);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.username()).isEqualTo("new_john");
            assertThat(result.email()).isEqualTo("new_john@example.com");
            verify(userRepository).findById(userId);
            verify(userRepository).existsByUsername("new_john");
            verify(userRepository).existsByEmail("new_john@example.com");
            verify(userRepository).save(testUser);
        }
    }

    @Nested
    @DisplayName("deleteUser Tests")
    class DeleteUserTests {

        @Test
        @DisplayName("Should throw BadRequest ResponseStatusException when deleting own account")
        void deleteUser_whenDeletingSelf_shouldThrowBadRequestException() {
            // Arrange
            String userId = "user-123";
            String currentUserId = "user-123";
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // Act
            ThrowingCallable act = () -> userService.deleteUser(userId, currentUserId);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(rse.getReason()).isEqualTo("Cannot delete your account.");
                    });
            verify(userRepository).findById(userId);
            verifyNoInteractions(redisTemplate);
            verify(userRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Should throw NotFoundException when target user to delete does not exist")
        void deleteUser_whenUserNotFound_shouldThrowNotFoundException() {
            // Arrange
            String userId = "non-existent-id";
            String currentUserId = "admin-user";
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            // Act
            ThrowingCallable act = () -> userService.deleteUser(userId, currentUserId);

            // Assert
            assertThatThrownBy(act)
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Whoops! user not found.");
            verify(userRepository).findById(userId);
            verifyNoInteractions(redisTemplate);
            verify(userRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Should add deleted user to Redis blacklist and delete user from repository")
        void deleteUser_whenDeletingOtherUser_shouldBlacklistInRedisAndDeleteUser() {
            // Arrange
            String userId = "user-123";
            String currentUserId = "admin-user-999";
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(redisTemplate.opsForValue()).thenReturn(valueOperations);

            // Act
            userService.deleteUser(userId, currentUserId);

            // Assert
            Duration expectedTtl = Duration.ofMillis(JwtService.EXPIRATION_TIME + 60_000);
            verify(userRepository).findById(userId);
            verify(redisTemplate).opsForValue();
            verify(valueOperations).set("deleted-users:user-123", "true", expectedTtl);
            verify(userRepository).delete(testUser);
            verify(userProducer).publishUserDeletion("user-123");
        }

        @Test
        @DisplayName("Should refuse when the manager has unfinished travels")
        void deleteMyAccount_unfinishedTravels_shouldThrowConflict() {
            // Arrange
            when(userRepository.findById("user-123")).thenReturn(Optional.of(testUser));
            when(travelClient.hasUnfinishedTravels("user-123")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.deleteMyAccount("user-123");

            // Assert
            assertThatThrownBy(act).isInstanceOfSatisfying(ResponseStatusException.class,
                    ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
            verify(userRepository, never()).delete(any());
            verifyNoInteractions(userProducer);
        }

        @Test
        @DisplayName("Should refuse when the traveler has unfinished bookings")
        void deleteMyAccount_unfinishedBookings_shouldThrowConflict() {
            // Arrange
            when(userRepository.findById("user-123")).thenReturn(Optional.of(testUser));
            when(bookingClient.hasUnfinishedBookings("user-123")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.deleteMyAccount("user-123");

            // Assert
            assertThatThrownBy(act).isInstanceOfSatisfying(ResponseStatusException.class,
                    ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
            verify(userRepository, never()).delete(any());
            verifyNoInteractions(userProducer);
        }

        @Test
        @DisplayName("Should refuse when the manager did not withdraw their money")
        void deleteMyAccount_unpaidEarnings_shouldThrowConflict() {
            // Arrange
            when(userRepository.findById("user-123")).thenReturn(Optional.of(testUser));
            when(paymentClient.hasUnpaidEarnings("user-123")).thenReturn(true);

            // Act
            ThrowingCallable act = () -> userService.deleteMyAccount("user-123");

            // Assert
            assertThatThrownBy(act).isInstanceOfSatisfying(ResponseStatusException.class,
                    ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
            verify(userRepository, never()).delete(any());
            verifyNoInteractions(userProducer);
        }

        @Test
        @DisplayName("Should delete my own account and tell the other services")
        void deleteMyAccount_nothingUnfinished_shouldDeleteAndSendEvent() {
            // Arrange
            when(userRepository.findById("user-123")).thenReturn(Optional.of(testUser));
            when(redisTemplate.opsForValue()).thenReturn(valueOperations);

            // Act
            userService.deleteMyAccount("user-123");

            // Assert
            verify(userRepository).delete(testUser);
            verify(userProducer).publishUserDeletion("user-123");
        }

        @Test
        @DisplayName("Should refuse when an admin deletes their own account")
        void deleteMyAccount_admin_shouldThrowBadRequest() {
            // Arrange
            testUser.setRole(Role.builder().name(RoleName.ADMIN).privileges(List.of()).build());
            when(userRepository.findById("user-123")).thenReturn(Optional.of(testUser));

            // Act
            ThrowingCallable act = () -> userService.deleteMyAccount("user-123");

            // Assert
            assertThatThrownBy(act).isInstanceOfSatisfying(ResponseStatusException.class,
                    ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
            verify(userRepository, never()).delete(any());
        }
    }
}
