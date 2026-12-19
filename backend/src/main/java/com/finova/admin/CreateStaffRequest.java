package com.finova.admin;

import com.finova.user.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateStaffRequest(
        @NotBlank(message = "First name is required")
        @Size(min = 2, max = 80)
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(min = 2, max = 80)
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[+0-9\\-\\s]{8,20}$", message = "Phone number format is invalid")
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72)
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
                message = "Password must include uppercase, lowercase, digit, and special character"
        )
        String password,

        @NotNull(message = "Role is required")
        RoleName role
) {
}
