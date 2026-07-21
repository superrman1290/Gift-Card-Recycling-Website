package com.shouka.auth;

import com.shouka.auth.service.AuthStateStore;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryAuthStateStore implements AuthStateStore {

    private final Map<String, String> registrationCodes = new ConcurrentHashMap<>();
    private final Map<String, Long> loginFailures = new ConcurrentHashMap<>();
    private final Set<String> blacklistedTokens = ConcurrentHashMap.newKeySet();

    @Override
    public void saveRegistrationCode(String mobile, String code, Duration ttl) {
        registrationCodes.put(mobile, code);
    }

    @Override
    public boolean consumeRegistrationCode(String mobile, String code) {
        return registrationCodes.remove(mobile, code);
    }

    @Override
    public boolean isLoginBlocked(String mobile, int maxFailures) {
        return loginFailures.getOrDefault(mobile, 0L) >= maxFailures;
    }

    @Override
    public long recordLoginFailure(String mobile, Duration ttl) {
        return loginFailures.merge(mobile, 1L, Long::sum);
    }

    @Override
    public void clearLoginFailures(String mobile) {
        loginFailures.remove(mobile);
    }

    @Override
    public void blacklistAccessToken(String tokenId, Duration ttl) {
        blacklistedTokens.add(tokenId);
    }

    @Override
    public boolean isAccessTokenBlacklisted(String tokenId) {
        return blacklistedTokens.contains(tokenId);
    }
}
