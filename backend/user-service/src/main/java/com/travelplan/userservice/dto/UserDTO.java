package com.travelplan.userservice.dto;

import java.time.Instant;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.travelplan.userservice.models.enums.RoleName;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

public class UserDTO {

    public static record RegisterInput(

            @NotBlank(message = "Username cannot be blank")
            @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, or hyphens")
            String username,

            @NotBlank(message = "Email cannot be blank")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password cannot be blank")
            @Size(min = 8, max = 128, message = "Password must be at least 8 characters")
            @Pattern(
                    regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!]).*$",
                    message = "Password must contain at least one digit, one lowercase, one uppercase, and one special character"
            )
            String password,
            @NotNull(message = "Role cannot be empty")
            RoleName role
    ) {
        public RegisterInput {
            username = username == null ? "" : username.trim();
            email = email == null ? "" : email.trim();
        }
    }

    public static record UserInput(

            @NotBlank(message = "Username cannot be blank")
            @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, or hyphens")
            String username,

            @NotBlank(message = "Email cannot be blank")
            @Email(message = "Invalid email format")
            String email
    ) {
        public UserInput {
            username = username == null ? "" : username.trim();
            email = email == null ? "" : email.trim();
        }
    }

    public static record LoginInput (
            String username,
            String password
    ) {}

    @Builder
    @JsonInclude(Include.NON_NULL)
    public static record UserOutput (
            String id,
            String username,
            String email,
            String token,
            String role,
            Set<String> authorities,
            Instant created_at,
            Instant updated_at            
    ) {}

}