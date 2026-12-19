package com.finova.user;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record UserProfileResponse(
        UUID id,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String phone,
        KycStatus kycStatus,
        boolean emailVerified,
        boolean active,
        LocalDate dateOfBirth,
        String addressLine,
        String city,
        String state,
        String postalCode,
        String country,
        boolean darkMode,
        boolean emailNotifications,
        Set<String> roles,
        Instant lastLoginAt,
        Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getKycStatus(),
                user.isEmailVerified(),
                user.isActive(),
                user.getDateOfBirth(),
                user.getAddressLine(),
                user.getCity(),
                user.getState(),
                user.getPostalCode(),
                user.getCountry(),
                user.isDarkMode(),
                user.isEmailNotifications(),
                user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toSet()),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
