package com.shouka.auth.service;

import java.time.Duration;

public interface AuthStateStore {

    void saveRegistrationCode(String mobile, String code, Duration ttl);

    boolean consumeRegistrationCode(String mobile, String code);

    boolean isLoginBlocked(String mobile, int maxFailures);

    long recordLoginFailure(String mobile, Duration ttl);

    void clearLoginFailures(String mobile);

    void blacklistAccessToken(String tokenId, Duration ttl);

    boolean isAccessTokenBlacklisted(String tokenId);
}
