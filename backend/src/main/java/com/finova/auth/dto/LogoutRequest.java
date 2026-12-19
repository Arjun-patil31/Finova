package com.finova.auth.dto;

public record LogoutRequest(
        String refreshToken
) {
}
