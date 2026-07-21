package com.shouka.enterprise.security;

import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisEnterpriseApiReplayStore implements EnterpriseApiReplayStore {
    private final StringRedisTemplate redisTemplate;

    public RedisEnterpriseApiReplayStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean claimNonce(String appKey, String nonce, Duration ttl) {
        Boolean claimed = redisTemplate.opsForValue()
                .setIfAbsent("enterprise:api:nonce:" + appKey + ":" + nonce, "1", ttl);
        return Boolean.TRUE.equals(claimed);
    }

    @Override
    public long incrementRate(String appKey, long epochMinute, Duration ttl) {
        String key = "enterprise:api:rate:" + appKey + ":" + epochMinute;
        Long value = redisTemplate.opsForValue().increment(key);
        if (value != null && value == 1L) redisTemplate.expire(key, ttl);
        return value == null ? Long.MAX_VALUE : value;
    }
}
