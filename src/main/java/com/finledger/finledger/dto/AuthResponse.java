package com.finledger.finledger.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {}