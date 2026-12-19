package com.finova.auth.dto;

import com.finova.user.UserProfileResponse;

public record RegisterResponse(
        UserProfileResponse user,
        boolean emailVerificationRequired
) {
}
