package com.shouka.common.security;

import java.time.Instant;
import java.util.Set;

public record AuthenticatedUser(
        Long userId,
        String mobile,
        Set<String> roles,
        String tokenId,
        Instant expiresAt) {

    public AuthenticatedUser {
        roles = Set.copyOf(roles);
    }
}
