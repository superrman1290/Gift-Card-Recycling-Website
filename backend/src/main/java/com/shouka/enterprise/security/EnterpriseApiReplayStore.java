package com.shouka.enterprise.security;

import java.time.Duration;

public interface EnterpriseApiReplayStore {
    boolean claimNonce(String appKey, String nonce, Duration ttl);
    long incrementRate(String appKey, long epochMinute, Duration ttl);
}
