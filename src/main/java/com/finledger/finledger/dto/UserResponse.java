package com.finledger.finledger.dto;

import com.finledger.finledger.entity.UserRole;
import java.time.Instant;

public record UserResponse(
        Long id,
        String email,
        UserRole role,
        Instant createdAt
) {}