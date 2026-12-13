
package com.atlasos.auth.dto;

import com.atlasos.user.entity.UserRole;

import java.util.UUID;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UUID userId,
        String email,
        UserRole role
) {}
